package edu.hitsz;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import edu.hitsz.application.game.EasyGame;
import edu.hitsz.ctrl.DifficultySwitchCtrl;

public class MainActivity extends AppCompatActivity {

    private EasyGame game;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        new DifficultySwitchCtrl(this);
    }

}
