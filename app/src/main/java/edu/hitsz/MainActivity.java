package edu.hitsz;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.application.game.EasyGame;

public class MainActivity extends AppCompatActivity {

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
