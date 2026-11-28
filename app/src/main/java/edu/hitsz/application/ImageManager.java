package edu.hitsz.application;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.aircraft.enemy.BossEnemy;
import edu.hitsz.aircraft.enemy.EliteEnemy;
import edu.hitsz.aircraft.enemy.ElitePlusEnemy;
import edu.hitsz.aircraft.enemy.EliteProEnemy;
import edu.hitsz.aircraft.enemy.MobEnemy;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.prop.BloodProp;
import edu.hitsz.prop.BombProp;
import edu.hitsz.prop.BulletPlusProp;
import edu.hitsz.prop.BulletProp;
import edu.hitsz.prop.FreezeProp;

/**
 * 综合管理图片的加载，访问。
 *
 * <p>原版通过 JavaFX 的静态代码块读取 classpath 图片，Android 上没有 classpath 资源，
 * 也不能在类初始化阶段拿到 Context，因此改为显式初始化：
 * 由 Android 入口在创建游戏对象之前调用 {@link #load(Context)}，之后全流程只读缓存。</p>
 *
 * <p>加载时关闭资源密度自动缩放（{@code inScaled = false}），保证
 * {@link Bitmap#getWidth()} / {@link Bitmap#getHeight()} 返回图片原始像素，
 * 使绘图尺寸与碰撞箱尺寸保持一致。</p>
 *
 * @author hitsz
 */
public final class ImageManager {

    /**
     * 类名-图片 映射，存储各基类的图片。
     * 可使用 CLASSNAME_IMAGE_MAP.get( obj.getClass().getName() ) 获得 obj 所属基类对应的图片。
     */
    private static final Map<String, Bitmap> CLASSNAME_IMAGE_MAP = new HashMap<>();

    /**
     * 是否已完成一次完整加载。重复调用 {@link #load(Context)} 不会重复解码。
     */
    private static boolean loaded;

    public static Bitmap BACKGROUND_IMAGE;
    public static Bitmap BACKGROUND_IMAGE_2;
    public static Bitmap BACKGROUND_IMAGE_3;
    public static Bitmap BACKGROUND_IMAGE_4;
    public static Bitmap BACKGROUND_IMAGE_5;

    public static Bitmap HERO_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap ELITE_ENEMY_IMAGE;
    public static Bitmap ELITE_PLUS_ENEMY_IMAGE;
    public static Bitmap ELITE_PRO_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;

    public static Bitmap PROP_BLOOD_IMAGE;
    public static Bitmap PROP_BOMB_IMAGE;
    public static Bitmap PROP_BULLET_IMAGE;
    public static Bitmap PROP_BULLET_PLUS_IMAGE;
    public static Bitmap PROP_FREEZE_IMAGE;

    private ImageManager() {
    }

    /**
     * 显式加载并缓存全部图片，重复调用直接返回。
     *
     * <p>只使用应用级 Context，不保存 Activity 引用；必须在创建英雄机和敌机等对象之前调用，
     * 因为飞行对象在构造时会读取图片尺寸、创建碰撞箱。</p>
     *
     * @param context 任意 Context，内部会转为 ApplicationContext
     * @throws IllegalStateException 任一图片解码失败时抛出，异常信息中带有资源名，便于定位
     */
    public static synchronized void load(Context context) {
        if (loaded) {
            return;
        }
        if (context == null) {
            throw new IllegalArgumentException("ImageManager.load(context) 的 context 不能为 null");
        }

        Resources resources = context.getApplicationContext().getResources();
        BitmapFactory.Options options = new BitmapFactory.Options();
        // 关闭密度缩放：Bitmap 宽高等于图片原始像素，绘制和碰撞使用同一套尺寸
        options.inScaled = false;

        BACKGROUND_IMAGE = decode(resources, options, R.drawable.bg, "bg");
        BACKGROUND_IMAGE_2 = decode(resources, options, R.drawable.bg2, "bg2");
        BACKGROUND_IMAGE_3 = decode(resources, options, R.drawable.bg3, "bg3");
        BACKGROUND_IMAGE_4 = decode(resources, options, R.drawable.bg4, "bg4");
        BACKGROUND_IMAGE_5 = decode(resources, options, R.drawable.bg5, "bg5");

        HERO_IMAGE = decode(resources, options, R.drawable.hero, "hero");
        MOB_ENEMY_IMAGE = decode(resources, options, R.drawable.mob, "mob");
        HERO_BULLET_IMAGE = decode(resources, options, R.drawable.bullet_hero, "bullet_hero");
        ENEMY_BULLET_IMAGE = decode(resources, options, R.drawable.bullet_enemy, "bullet_enemy");
        ELITE_ENEMY_IMAGE = decode(resources, options, R.drawable.elite, "elite");
        ELITE_PLUS_ENEMY_IMAGE = decode(resources, options, R.drawable.elite_plus, "elite_plus");
        ELITE_PRO_ENEMY_IMAGE = decode(resources, options, R.drawable.elite_pro, "elite_pro");
        BOSS_ENEMY_IMAGE = decode(resources, options, R.drawable.boss, "boss");

        PROP_BLOOD_IMAGE = decode(resources, options, R.drawable.prop_blood, "prop_blood");
        PROP_BOMB_IMAGE = decode(resources, options, R.drawable.prop_bomb, "prop_bomb");
        PROP_BULLET_IMAGE = decode(resources, options, R.drawable.prop_bullet, "prop_bullet");
        PROP_BULLET_PLUS_IMAGE = decode(resources, options, R.drawable.prop_bullet_plus, "prop_bullet_plus");
        PROP_FREEZE_IMAGE = decode(resources, options, R.drawable.prop_freeze, "prop_freeze");

        CLASSNAME_IMAGE_MAP.put(HeroAircraft.class.getName(), HERO_IMAGE);
        CLASSNAME_IMAGE_MAP.put(MobEnemy.class.getName(), MOB_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(HeroBullet.class.getName(), HERO_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EnemyBullet.class.getName(), ENEMY_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EliteEnemy.class.getName(), ELITE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(ElitePlusEnemy.class.getName(), ELITE_PLUS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EliteProEnemy.class.getName(), ELITE_PRO_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BossEnemy.class.getName(), BOSS_ENEMY_IMAGE);

        CLASSNAME_IMAGE_MAP.put(BloodProp.class.getName(), PROP_BLOOD_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BombProp.class.getName(), PROP_BOMB_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BulletProp.class.getName(), PROP_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BulletPlusProp.class.getName(), PROP_BULLET_PLUS_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FreezeProp.class.getName(), PROP_FREEZE_IMAGE);

        loaded = true;
    }

    /**
     * 按类名取图片。
     *
     * @param className 完整类名，例如 {@code edu.hitsz.aircraft.HeroAircraft}
     * @return 对应图片，未注册时返回 null
     */
    public static Bitmap get(String className) {
        return CLASSNAME_IMAGE_MAP.get(className);
    }

    /**
     * 按对象所属类取图片。
     *
     * @param obj 游戏对象
     * @return 对应图片，obj 为 null 或未注册时返回 null
     */
    public static Bitmap get(Object obj) {
        if (obj == null) {
            return null;
        }
        return get(obj.getClass().getName());
    }

    /**
     * 解码单张图片。
     *
     * @param resources 资源对象
     * @param options   统一的解码选项
     * @param resId     资源 ID
     * @param name      资源名，仅用于异常信息
     * @return 解码后的 Bitmap，非 null
     */
    private static Bitmap decode(Resources resources, BitmapFactory.Options options, int resId, String name) {
        Bitmap bitmap = BitmapFactory.decodeResource(resources, resId, options);
        if (bitmap == null) {
            throw new IllegalStateException("图片解码失败: drawable/" + name + " (resId=" + resId + ")");
        }
        return bitmap;
    }
}
