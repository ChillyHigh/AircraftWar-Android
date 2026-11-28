package edu.hitsz.application;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import edu.hitsz.R;

/**
 * 音频管理器，负责游戏中所有音效和背景音乐的播放。
 *
 * <p>实验三：背景音乐由 MediaPlayer 循环播放，短音效由 SoundPool 播放。
 * 所有播放器操作统一投递到主线程 {@link #audioHandler} 串行执行，游戏线程只负责发命令。</p>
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
     * 音频操作统一在主线程串行执行，避免 MediaPlayer/SoundPool 跨线程调用。
     */
    private static final Handler audioHandler = new Handler(Looper.getMainLooper());

    /**
     * 应用级 Context，不使用 Activity 引用，避免生命周期泄漏。
     */
    private static Context appContext;

    private static MediaPlayer bgmPlayer;

    /**
     * 当前背景音乐资源 ID，0 表示没有曲目。
     */
    private static int currentBgm;

    /**
     * 音乐开关，默认开启，只控制背景音乐。
     */
    private static boolean musicEnabled = true;

    /**
     * 页面是否活跃：onResume 后为 true，onPause 后为 false。
     */
    private static boolean pageActive = false;

    private static SoundPool soundPool;

    /**
     * 资源 ID → SoundPool 返回的 soundId。
     */
    private static final Map<Integer, Integer> SOUND_IDS = new HashMap<>();

    /**
     * 已经完成解码、可以直接播放的 soundId。
     */
    private static final Set<Integer> LOADED_SOUND_IDS = new HashSet<>();

    private AudioManager() {
    }

    /**
     * 初始化音频资源：保存应用级 Context，创建 SoundPool 并预加载四个短音效。
     *
     * <p>由页面在创建游戏对象之前调用，与 {@code ImageManager.load(context)} 的命名保持一致。</p>
     *
     * @param context 任意 Context，内部转为 ApplicationContext
     */
    public static void load(Context context) {
        appContext = context.getApplicationContext();
        if (soundPool != null) {
            return;
        }

        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setAudioAttributes(attributes)
                .setMaxStreams(3)
                .build();
        soundPool.setOnLoadCompleteListener((pool, sampleId, status) ->
                // 加载完成回调来自 SoundPool 线程，交回主线程更新状态
                audioHandler.post(() -> {
                    if (status == 0) {
                        LOADED_SOUND_IDS.add(sampleId);
                    }
                }));

        loadSound(BULLET_HIT);
        loadSound(BOMB_EXPLOSION);
        loadSound(GET_SUPPLY);
        loadSound(GAME_OVER);
    }

    /**
     * 设置音乐开关，只控制普通与 Boss 背景音乐，短音效不受影响。
     *
     * @param enabled true 播放背景音乐，false 保持背景静音
     */
    public static void setMusicEnabled(boolean enabled) {
        audioHandler.post(() -> {
            musicEnabled = enabled;
            applyBgmState();
        });
    }

    /**
     * 按资源 ID 播放背景音乐，循环播放。
     *
     * @param resourceId 背景音乐资源 ID，例如 {@link #BGM}
     */
    public static void playBGM(int resourceId) {
        audioHandler.post(() -> selectBackground(resourceId));
    }

    /**
     * 停止背景音乐，并清除待恢复的曲目。
     */
    public static void stopBGM() {
        audioHandler.post(() -> {
            releaseBgmPlayer();
            currentBgm = 0;
        });
    }

    /**
     * 播放一次短音效。
     *
     * @param resourceId 音效资源 ID，例如 {@link #BULLET_HIT}
     */
    public static void playSound(int resourceId) {
        audioHandler.post(() -> {
            if (soundPool == null || !pageActive) {
                return;
            }
            Integer soundId = SOUND_IDS.get(resourceId);
            if (soundId == null || !LOADED_SOUND_IDS.contains(soundId)) {
                // 资源还没解码完成，本次不播放
                return;
            }
            soundPool.play(soundId, 1.0f, 1.0f, 1, 0, 1.0f);
        });
    }

    /**
     * 页面暂停：保存背景音乐播放位置并暂停，短音效暂停。
     */
    public static void pause() {
        audioHandler.post(() -> {
            pageActive = false;
            // MediaPlayer.pause 会保留当前位置，恢复时继续播放
            pauseBgmIfPlaying();
            if (soundPool != null) {
                soundPool.autoPause();
            }
        });
    }

    /**
     * 页面恢复：继续播放背景音乐，短音效恢复。
     */
    public static void resume() {
        audioHandler.post(() -> {
            pageActive = true;
            applyBgmState();
            if (soundPool != null) {
                soundPool.autoResume();
            }
        });
    }

    /**
     * 释放播放器与音效池。
     */
    public static void release() {
        audioHandler.post(() -> {
            releaseBgmPlayer();
            currentBgm = 0;
            if (soundPool != null) {
                soundPool.setOnLoadCompleteListener(null);
                soundPool.release();
                soundPool = null;
            }
            SOUND_IDS.clear();
            LOADED_SOUND_IDS.clear();
            appContext = null;
            pageActive = false;
        });
    }

    private static void loadSound(int resourceId) {
        if (soundPool == null || appContext == null) {
            return;
        }
        int soundId = soundPool.load(appContext, resourceId, 1);
        SOUND_IDS.put(resourceId, soundId);
    }

    /**
     * 切换背景音乐。
     *
     * <p>同一曲目沿用当前播放位置；曲目变化时释放旧播放器，创建新播放器并开启循环，
     * 最后按音乐开关与页面状态决定是否开始播放。</p>
     */
    private static void selectBackground(int resourceId) {
        if (resourceId == 0) {
            return;
        }
        if (resourceId == currentBgm && bgmPlayer != null) {
            applyBgmState();
            return;
        }

        releaseBgmPlayer();
        currentBgm = resourceId;
        if (appContext == null) {
            return;
        }

        // create 返回的实例已经完成同步准备，随后设置循环
        bgmPlayer = MediaPlayer.create(appContext, resourceId);
        if (bgmPlayer == null) {
            currentBgm = 0;
            return;
        }
        bgmPlayer.setLooping(true);
        applyBgmState();
    }

    /**
     * 根据音乐开关、页面状态和播放器状态决定开始或暂停背景音乐。
     */
    private static void applyBgmState() {
        if (bgmPlayer == null || currentBgm == 0) {
            return;
        }
        boolean shouldPlay = musicEnabled && pageActive;
        if (shouldPlay) {
            if (!bgmPlayer.isPlaying()) {
                bgmPlayer.start();
            }
        } else {
            pauseBgmIfPlaying();
        }
    }

    private static void pauseBgmIfPlaying() {
        if (bgmPlayer != null && bgmPlayer.isPlaying()) {
            bgmPlayer.pause();
        }
    }

    private static void releaseBgmPlayer() {
        if (bgmPlayer == null) {
            return;
        }
        try {
            bgmPlayer.stop();
        } catch (IllegalStateException ignored) {
            // 播放器已处于停止状态，直接释放即可
        }
        bgmPlayer.release();
        bgmPlayer = null;
    }
}
