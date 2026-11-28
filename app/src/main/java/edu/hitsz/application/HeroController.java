package edu.hitsz.application;

import android.view.MotionEvent;
import android.view.View;

import edu.hitsz.aircraft.HeroAircraft;

/**
 * 英雄机控制类：把触摸事件转换为逻辑坐标，控制英雄机移动。
 *
 * <p>原版监听 JavaFX 鼠标事件，Android 上改为 {@link View.OnTouchListener}：
 * 只跟踪第一个按下的触点，用 {@link GameRenderer#getScreenTransform()} 的同一组
 * 缩放/偏移参数做逆变换，留白区域（画面之外）的输入直接忽略。</p>
 *
 * <p>位置写入与成员A的碰撞、绘制读取使用同一把英雄机对象锁，避免主线程和游戏线程同时
 * 修改/读取位置。</p>
 *
 * @author hitsz
 */
public final class HeroController implements View.OnTouchListener {

    private final HeroAircraft heroAircraft;
    private final GameRenderer renderer;

    /**
     * 当前跟踪的触点 id，-1 表示没有活动触点。
     */
    private int activePointerId = -1;

    public HeroController(HeroAircraft heroAircraft, GameRenderer renderer) {
        if (heroAircraft == null) {
            throw new IllegalArgumentException("heroAircraft 不能为 null");
        }
        if (renderer == null) {
            throw new IllegalArgumentException("renderer 不能为 null");
        }
        this.heroAircraft = heroAircraft;
        this.renderer = renderer;
    }

    @Override
    public boolean onTouch(View view, MotionEvent event) {
        if (event == null) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                activePointerId = event.getPointerId(0);
                moveHero(event, 0);
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                int index = event.findPointerIndex(activePointerId);
                if (index >= 0) {
                    moveHero(event, index);
                }
                break;
            }
            case MotionEvent.ACTION_POINTER_UP: {
                int index = event.getActionIndex();
                if (event.getPointerId(index) == activePointerId) {
                    activePointerId = -1;
                }
                break;
            }
            case MotionEvent.ACTION_UP: {
                activePointerId = -1;
                if (view != null) {
                    view.performClick();
                }
                break;
            }
            case MotionEvent.ACTION_CANCEL: {
                activePointerId = -1;
                break;
            }
            default:
                break;
        }
        // 消费全部触摸事件，避免 View 再做默认处理
        return true;
    }

    /**
     * 把指定触点的屏幕坐标转换为逻辑坐标，并把英雄机中心限制在可玩区域内。
     */
    private void moveHero(MotionEvent event, int index) {
        float[] transform = renderer.getScreenTransform();
        if (transform[0] <= 0f) {
            // Surface 尚未就绪，无法换算
            return;
        }

        float x = (event.getX(index) - transform[1]) / transform[0];
        float y = (event.getY(index) - transform[2]) / transform[0];

        // 留白区域的输入不移动飞机
        if (x < 0f || x > Main.WINDOW_WIDTH || y < 0f || y > Main.WINDOW_HEIGHT) {
            return;
        }

        synchronized (heroAircraft) {
            float halfWidth = (float) (heroAircraft.getWidth() * heroAircraft.getScale() / 2.0);
            float halfHeight = (float) (heroAircraft.getHeight() * heroAircraft.getScale() / 2.0);
            x = Math.max(halfWidth, Math.min(x, Main.WINDOW_WIDTH - halfWidth));
            y = Math.max(halfHeight, Math.min(y, Main.WINDOW_HEIGHT - halfHeight));
            heroAircraft.setLocation(x, y);
        }
    }
}
