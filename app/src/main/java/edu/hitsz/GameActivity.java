package edu.hitsz;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;

import edu.hitsz.application.game.AbstractGame;
import edu.hitsz.application.game.EasyGame;
import edu.hitsz.application.game.HardGame;
import edu.hitsz.application.game.NormalGame;
import edu.hitsz.ctrl.DifficultySwitchCtrl;

public class GameActivity extends AppCompatActivity {
    public static final String EXTRA_DIFFICULTY = "difficulty";
    public static final String EXTRA_MUSIC_ENABLED = "music_enabled";

    private AbstractGame game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DifficultySwitchCtrl.Difficulty difficulty = IntentCompat.getSerializableExtra(
                getIntent(), EXTRA_DIFFICULTY, DifficultySwitchCtrl.Difficulty.class);
        boolean musicEnabled = getIntent()
                .getBooleanExtra(EXTRA_MUSIC_ENABLED, true);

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
        setContentView(game);
    }

    @Override
    protected void onResume() {
        super.onResume();
        game.resumeGame();
    }

    @Override
    protected void onPause() {
        game.pauseGame();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
