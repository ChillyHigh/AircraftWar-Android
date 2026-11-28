package edu.hitsz;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.application.game.EasyGame;

/**
 * 游戏入口：固定进入简单模式。
 *
 * <p>原版的 JavaFX 入口与难度选择页面本次不迁移。Activity 只负责创建游戏视图、
 * 转发生命周期事件；图片加载、游戏线程和 Surface 就绪判断由 EasyGame 内部完成。</p>
 *
 * <p>不使用布局文件：游戏视图本身是 SurfaceView，直接作为内容视图铺满窗口，
 * 因此没有 {@code findViewById} 和 Insets 内边距处理，避免挤压画面造成坐标偏移。</p>
 */
public class MainActivity extends AppCompatActivity {

    /**
     * 当前对局。由 EasyGame 在内部完成图片加载、对象创建和游戏线程管理。
     */
    private EasyGame game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        game = new EasyGame(this);
        setContentView(game);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (game != null) {
            game.resumeGame();
        }
    }

    @Override
    protected void onPause() {
        if (game != null) {
            game.pauseGame();
        }
        super.onPause();
    }
}
