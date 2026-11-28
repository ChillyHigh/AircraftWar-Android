package edu.hitsz.application;

import android.content.Context;

import edu.hitsz.R;

/**
 * 音频管理器，负责游戏中所有音效和背景音乐的播放。
 *
 * <p>实验三：资源参数由桌面路径字符串改为 Android 原生资源 ID；背景音乐和短音效
 * 的播放实现分别由 MediaPlayer、SoundPool 在后续步骤完成。当前保留方法签名，
 * 供 GameActivity 与游戏对象按资源 ID 接线。</p>
 */
public class AudioManager {

    /**
     * 背景音乐资源。
     */
    public static final int BGM = R.raw.bgm;
    public static final int BGM_BOSS = R.raw.bgm_boss;

    /**
     * 短音效资源。
     */
    public static final int BULLET_HIT = R.raw.bullet_hit;
    public static final int BOMB_EXPLOSION = R.raw.bomb_explosion;
    public static final int GET_SUPPLY = R.raw.get_supply;
    public static final int GAME_OVER = R.raw.game_over;

    /**
     * 原版常量保留；工程中没有对应资源，仅作为历史定义。
     */
    public static final String LASER_CANNON = "/extraSounds/Splatshot.wav";

    /**
     * 应用级 Context，不使用 Activity 引用，避免生命周期泄漏。
     */
    private static Context appContext;

    private AudioManager() {
    }

    /**
     * 初始化音频资源。
     *
     * <p>由页面在创建游戏对象之前调用，与 {@code ImageManager.load(context)} 的命名保持一致。</p>
     *
     * @param context 任意 Context，内部转为 ApplicationContext
     */
    public static void load(Context context) {
        appContext = context.getApplicationContext();
        // TODO 步骤 4：创建 SoundPool，预加载四个短音效
    }

    /**
     * 设置音乐开关，只控制普通与 Boss 背景音乐，短音效不受影响。
     *
     * @param enabled true 播放背景音乐，false 保持背景静音
     */
    public static void setMusicEnabled(boolean enabled) {
        // TODO 步骤 5：保存开关状态，并按当前曲目与页面状态暂停或恢复背景音乐
    }

    /**
     * 按资源 ID 播放背景音乐，循环播放。
     *
     * @param resourceId 背景音乐资源 ID，例如 {@link #BGM}
     */
    public static void playBGM(int resourceId) {
        // TODO 步骤 3：切换到指定曲目，相同曲目沿用当前播放位置
    }

    /**
     * 停止背景音乐，并清除待恢复的曲目。
     */
    public static void stopBGM() {
        // TODO 步骤 3：结束当前背景播放
    }

    /**
     * 播放一次短音效。
     *
     * @param resourceId 音效资源 ID，例如 {@link #BULLET_HIT}
     */
    public static void playSound(int resourceId) {
        // TODO 步骤 4：从已加载的音效映射中取 soundId 并播放
    }

    /**
     * 页面暂停：保存背景音乐播放位置并暂停，短音效暂停。
     */
    public static void pause() {
        // TODO 步骤 5
    }

    /**
     * 页面恢复：继续播放背景音乐，短音效恢复。
     */
    public static void resume() {
        // TODO 步骤 5
    }

    /**
     * 释放播放器与音效池。
     */
    public static void release() {
        // TODO 步骤 5
    }
}
