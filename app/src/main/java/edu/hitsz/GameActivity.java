package edu.hitsz;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;
import edu.hitsz.application.AudioManager;
import edu.hitsz.application.game.AbstractGame;
import edu.hitsz.application.game.EasyGame;
import edu.hitsz.application.game.NormalGame;
import edu.hitsz.application.game.HardGame;
import edu.hitsz.ctrl.DifficultySwitchCtrl;
import edu.hitsz.network.BattleClient;
import java.util.Locale;

public class GameActivity extends AppCompatActivity implements BattleClient.Listener {
    public static final String EXTRA_DIFFICULTY = "difficulty";
    public static final String EXTRA_MUSIC_ENABLED = "music_enabled";
    public static final String EXTRA_MODE = "mode";
    private AbstractGame game;
    private Handler handler;
    private BattleClient battleClient;
    private DifficultySwitchCtrl.Difficulty difficulty;
    private boolean battle, active, started, dead, finished;
    private int playerId, ownScore;
    private TextView status, scores;
    private AlertDialog resultDialog;
    private final ActivityResultLauncher<String> localNetworkPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    battleClient.connect(difficulty.name().toLowerCase(Locale.ROOT));
                } else {
                    onInterrupted(getString(R.string.battle_network_permission_denied));
                }
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        difficulty = IntentCompat.getSerializableExtra(getIntent(), EXTRA_DIFFICULTY,
                DifficultySwitchCtrl.Difficulty.class);
        battle = "battle".equals(getIntent().getStringExtra(EXTRA_MODE));
        AudioManager.load(getApplicationContext());
        AudioManager.setMusicEnabled(getIntent().getBooleanExtra(EXTRA_MUSIC_ENABLED, true));
        handler = new Handler(Looper.getMainLooper()) {
            @Override public void handleMessage(Message message) {
                if (message.what == AbstractGame.MSG_SCORE_CHANGED) {
                    ownScore = message.arg1;
                    if (battle && !finished) battleClient.sendScore(ownScore);
                } else if (message.what == AbstractGame.MSG_GAME_OVER) {
                    ownScore = message.getData().getInt("score");
                    game.pauseGame();
                    dead = true;
                    if (battle) {
                        if (!finished) {
                            status.setText(R.string.battle_wait_end);
                            battleClient.sendDead(ownScore);
                        }
                    } else {
                        openRank();
                    }
                }
            }
        };
        if (battle) {
            setContentView(R.layout.activity_battle);
            status = findViewById(R.id.battle_status);
            scores = findViewById(R.id.battle_scores);
            battleClient = new BattleClient(this);
            // Android 17起，访问电脑上的局域网服务需要用户授权。
            if (Build.VERSION.SDK_INT >= 37
                    && checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK)
                    != PackageManager.PERMISSION_GRANTED) {
                localNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK);
            } else {
                battleClient.connect(difficulty.name().toLowerCase(Locale.ROOT));
            }
        } else {
            started = true;
            createGame();
        }
    }

    private void createGame() {
        switch (difficulty) {
            case EASY: game = new EasyGame(this); break;
            case NORMAL: game = new NormalGame(this); break;
            case HARD: game = new HardGame(this); break;
        }
        game.setGameHandler(handler);
        if (battle) {
            FrameLayout container = findViewById(R.id.battle_game);
            container.addView(game);
        } else {
            setContentView(game);
        }
        AudioManager.playBGM(AudioManager.BGM);
        resumeIfReady();
    }

    // 等待期间和阵亡后，页面仍接收消息，游戏线程只在进行中恢复。
    private void resumeIfReady() {
        if (active && started && !dead && !finished) game.resumeGame();
    }

    @Override public void onWaiting() { status.setText(R.string.battle_waiting); }
    @Override public void onStart(String roomId, int id) {
        playerId = id;
        started = true;
        status.setText(R.string.battle_playing);
        scores.setText(getString(R.string.battle_scores, 0, 0));
        createGame();
    }
    @Override public void onState(int a, int b, boolean da, boolean db) {
        if (finished) return;
        scores.setText(getString(R.string.battle_scores, playerId == 1 ? a : b, playerId == 1 ? b : a));
        status.setText(dead ? R.string.battle_wait_end
                : (playerId == 1 ? db : da) ? R.string.battle_rival_dead : R.string.battle_playing);
    }
    @Override public void onResult(int a, int b, int winner) {
        if (finished) return;
        finished = true;
        ownScore = playerId == 1 ? a : b;
        game.pauseGame();
        AudioManager.stopBGM();
        scores.setText(getString(R.string.battle_scores, ownScore, playerId == 1 ? b : a));
        int title = winner == 0 ? R.string.battle_draw
                : winner == playerId ? R.string.battle_win : R.string.battle_lose;
        status.setText(title);
        battleClient.close();
        resultDialog = new AlertDialog.Builder(this).setTitle(title)
                .setMessage(getString(R.string.battle_final_scores, a, b))
                .setPositiveButton(R.string.battle_view_rank, (dialog, which) -> openRank())
                .setOnCancelListener(dialog -> finish()).show();
    }
    @Override public void onInterrupted(String reason) {
        if (finished) return;
        finished = true;
        if (started) game.pauseGame();
        AudioManager.stopBGM();
        battleClient.close();
        status.setText(R.string.battle_interrupted);
        resultDialog = new AlertDialog.Builder(this).setTitle(R.string.battle_interrupted)
                .setMessage(reason).setPositiveButton(android.R.string.ok,
                        (dialog, which) -> finish()).setOnCancelListener(dialog -> finish()).show();
    }
    private void openRank() {
        Intent intent = new Intent(this, RankActivity.class);
        intent.putExtra(RankActivity.EXTRA_SCORE, ownScore);
        intent.putExtra(RankActivity.EXTRA_DIFFICULTY, difficulty.name().toLowerCase(Locale.ROOT));
        intent.putExtra(EXTRA_MODE, battle ? "battle" : "single");
        startActivity(intent);
        finish();
    }
    @Override protected void onResume() {
        super.onResume();
        active = true;
        AudioManager.resume();
        resumeIfReady();
    }
    @Override protected void onPause() {
        active = false;
        if (started) game.pauseGame();
        AudioManager.pause();
        super.onPause();
    }
    @Override protected void onDestroy() {
        if (battle) battleClient.close();
        if (resultDialog != null) resultDialog.dismiss();
        handler.removeCallbacksAndMessages(null);
        AudioManager.release();
        super.onDestroy();
    }
}
