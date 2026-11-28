package edu.hitsz.application;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.SurfaceHolder;

import java.util.List;

import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.prop.BaseProp;

/**
 * 画面渲染器：负责画布获取与提交、画面缩放与偏移、背景滚动、对象与状态文字绘制。
 *
 * <p>原版 {@code AbstractGame} 中 "Render 各部分" 的代码迁移到这里。成员A的游戏线程在每轮
 * 更新后调用 {@link #render}，本类只读取游戏状态，不修改对象列表和游戏规则。
 * 背景滚动位置由游戏线程推进，通过 {@link #render} 的最后一个参数传入。</p>
 *
 * <p>缩放与偏移以实际 Surface（Canvas）尺寸为准，触摸逆变换通过
 * {@link #getScreenTransform()} 读取同一组参数快照，保证画面与输入一致。</p>
 */
public final class GameRenderer {

    /**
     * 逻辑宽高，沿用原版 512×768。与背景图片像素尺寸一致，所有游戏对象坐标都在这套坐标系里。
     */
    private static final float LOGICAL_WIDTH = Main.WINDOW_WIDTH;
    private static final float LOGICAL_HEIGHT = Main.WINDOW_HEIGHT;

    private final SurfaceHolder holder;
    private final Bitmap background;

    /**
     * 图片画笔：开启抗锯齿与位图过滤，缩放绘制时边缘更平滑。
     */
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    /**
     * 文字画笔：单独一份，避免绘制文字时修改的字体、颜色影响图片绘制。
     */
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /**
     * 背景绘制的临时目标矩形，复用避免每帧分配。
     */
    private final RectF backgroundDst = new RectF();

    private float scale;
    private float offsetX;
    private float offsetY;

    public GameRenderer(SurfaceHolder holder, Bitmap background) {
        this.holder = holder;
        this.background = background;
        textPaint.setColor(Color.rgb(255, 0, 0));
        textPaint.setTextSize(22f);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    /**
     * 按实际画布尺寸重新计算等比缩放和居中偏移。
     *
     * @param width  画布宽
     * @param height 画布高
     */
    public synchronized void resize(int width, int height) {
        if (width <= 0 || height <= 0) {
            scale = 0f;
            offsetX = 0f;
            offsetY = 0f;
            return;
        }
        scale = Math.min(width / LOGICAL_WIDTH, height / LOGICAL_HEIGHT);
        offsetX = (width - LOGICAL_WIDTH * scale) / 2f;
        offsetY = (height - LOGICAL_HEIGHT * scale) / 2f;
    }

    /**
     * 返回当前变换参数快照，供触摸坐标逆变换使用。
     *
     * @return 长度为 3 的数组：{scale, offsetX, offsetY}
     */
    public synchronized float[] getScreenTransform() {
        return new float[]{scale, offsetX, offsetY};
    }

    /**
     * 绘制一帧。
     *
     * @param hero         英雄机
     * @param heroBullets  英雄机子弹
     * @param enemyBullets 敌机子弹
     * @param enemies      敌机
     * @param props        道具
     * @param score        当前分数
     * @param backgroundTop 背景滚动位置（逻辑坐标，取值 [0, 逻辑高度)），由游戏线程推进
     */
    public synchronized void render(HeroAircraft hero,
                                    List<BaseBullet> heroBullets,
                                    List<BaseBullet> enemyBullets,
                                    List<AbstractEnemy> enemies,
                                    List<BaseProp> props,
                                    int score,
                                    int backgroundTop) {
        Canvas canvas = null;
        try {
            try {
                canvas = holder.lockCanvas();
            } catch (IllegalStateException e) {
                // Surface 已经销毁（页面退出或重建中），本轮放弃绘制，线程由调用方停止
                return;
            }
            if (canvas == null) {
                return;
            }

            resize(canvas.getWidth(), canvas.getHeight());
            canvas.drawColor(Color.BLACK);

            float[] transform = getScreenTransform();
            if (transform[0] <= 0f) {
                return;
            }

            int saved = canvas.save();
            try {
                canvas.translate(transform[1], transform[2]);
                canvas.scale(transform[0], transform[0]);
                canvas.clipRect(0f, 0f, LOGICAL_WIDTH, LOGICAL_HEIGHT);

                drawBackground(canvas, backgroundTop);
                drawObjects(canvas, enemyBullets);
                drawObjects(canvas, heroBullets);
                drawObjects(canvas, enemies);
                drawObjects(canvas, props);
                drawObject(canvas, hero);
                drawScoreAndLife(canvas, hero, score);
            } finally {
                canvas.restoreToCount(saved);
            }
        } finally {
            if (canvas != null) {
                holder.unlockCanvasAndPost(canvas);
            }
        }
    }

    /**
     * 绘制两张连续背景：位于 {@code top - height} 和 {@code top}，背景图缩放到逻辑宽高。
     */
    private void drawBackground(Canvas canvas, int backgroundTop) {
        if (background == null) {
            return;
        }
        float top = (float) backgroundTop;

        backgroundDst.set(0f, top - LOGICAL_HEIGHT, LOGICAL_WIDTH, top);
        canvas.drawBitmap(background, null, backgroundDst, paint);

        backgroundDst.set(0f, top, LOGICAL_WIDTH, top + LOGICAL_HEIGHT);
        canvas.drawBitmap(background, null, backgroundDst, paint);
    }

    private void drawObjects(Canvas canvas, List<? extends AbstractFlyingObject> objects) {
        if (objects == null || objects.isEmpty()) {
            return;
        }
        for (AbstractFlyingObject object : objects) {
            drawObject(canvas, object);
        }
    }

    /**
     * 绘制单个对象：对象坐标表示图片中心，绘制时以中心为原点平移、旋转、缩放。
     */
    private void drawObject(Canvas canvas, AbstractFlyingObject object) {
        if (object == null || object.notValid()) {
            return;
        }
        Bitmap bitmap = object.getImage();
        if (bitmap == null || bitmap.isRecycled()) {
            return;
        }
        float objectScale = (float) object.getScale();
        if (objectScale <= 0f) {
            return;
        }

        int saved = canvas.save();
        try {
            canvas.translate((float) object.getLocationX(), (float) object.getLocationY());
            canvas.rotate((float) object.getDrawRotation());
            canvas.scale(objectScale, objectScale);
            canvas.drawBitmap(bitmap, -bitmap.getWidth() / 2f, -bitmap.getHeight() / 2f, paint);
        } finally {
            canvas.restoreToCount(saved);
        }
    }

    /**
     * 绘制分数与生命值。文字在逻辑坐标系内绘制，随画面统一缩放。
     */
    private void drawScoreAndLife(Canvas canvas, HeroAircraft hero, int score) {
        canvas.drawText("SCORE: " + score, 10f, 25f, textPaint);
        if (hero != null) {
            canvas.drawText("LIFE: " + hero.getHp(), 10f, 47f, textPaint);
        }
    }
}
