package edu.hitsz;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.content.Intent;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;

import edu.hitsz.application.AudioManager;
import edu.hitsz.application.game.AbstractGame;
import edu.hitsz.application.game.EasyGame;
import edu.hitsz.application.game.HardGame;
import edu.hitsz.application.game.NormalGame;
import edu.hitsz.ctrl.DifficultySwitchCtrl;

public class GameActivity extends AppCompatActivity {
    public static final String EXTRA_DIFFICULTY = "difficulty";
    public static final String EXTRA_MUSIC_ENABLED = "music_enabled";

    private AbstractGame game;
    private Handler handler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DifficultySwitchCtrl.Difficulty difficulty = IntentCompat.getSerializableExtra(
                getIntent(), EXTRA_DIFFICULTY, DifficultySwitchCtrl.Difficulty.class);
        boolean musicEnabled = getIntent()
                .getBooleanExtra(EXTRA_MUSIC_ENABLED, true);

        AudioManager.load(getApplicationContext());
        AudioManager.setMusicEnabled(musicEnabled);

        if (difficulty != null) {
            switch (difficulty) {
                case EASY:
                    game = new EasyGame(this);
                    break;
                case NORMAL:
                    game = new NormalGame(this);
                    break;
                case HARD:
                    game = new HardGame(this);
                    break;
            }
        }
        else{
            game = new EasyGame(this);
        }
        handler = new Handler(Looper.getMainLooper()) {
            @Override
            public void handleMessage(Message message) {
                if (message.what == AbstractGame.MSG_GAME_OVER) {
                    Bundle result = message.getData();
                    int score = result.getInt("score");
                    String difficulty = result.getString("difficulty");
                    game.pauseGame();
                    Intent intent = new Intent(GameActivity.this, RankActivity.class);
                    intent.putExtra(RankActivity.EXTRA_SCORE, score);
                    intent.putExtra(RankActivity.EXTRA_DIFFICULTY, difficulty);
                    startActivity(intent);
                    finish();
                }
            }
        };
        game.setGameHandler(handler);
        setContentView(game);
        AudioManager.playBGM(AudioManager.BGM);
    }

    @Override
    protected void onResume() {
        super.onResume();
        AudioManager.resume();
        game.resumeGame();
    }

    @Override
    protected void onPause() {
        game.pauseGame();
        AudioManager.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        AudioManager.release();
        super.onDestroy();
    }
}
