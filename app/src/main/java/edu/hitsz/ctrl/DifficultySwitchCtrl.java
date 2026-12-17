package edu.hitsz.ctrl;



import android.app.Activity;
import android.content.Intent;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioGroup;

import edu.hitsz.GameActivity;
import edu.hitsz.R;

public class DifficultySwitchCtrl {

    public DifficultySwitchCtrl(Activity activity) {
        RadioGroup modes = activity.findViewById(R.id.mode_group);
        RadioGroup difficulties = activity.findViewById(R.id.difficulty_group);
        CheckBox music = activity.findViewById(R.id.music_enabled);
        Button start = activity.findViewById(R.id.start_game);

        start.setOnClickListener(view -> {
            Difficulty difficulty = Difficulty.EASY;
            int selected = difficulties.getCheckedRadioButtonId();
            if (selected == R.id.difficulty_normal) {
                difficulty = Difficulty.NORMAL;
            } else if (selected == R.id.difficulty_hard) {
                difficulty = Difficulty.HARD;
            }

            Intent intent = new Intent(activity, GameActivity.class);
            intent.putExtra(GameActivity.EXTRA_MODE,
                    modes.getCheckedRadioButtonId() == R.id.mode_battle ? "battle" : "single");
            intent.putExtra(GameActivity.EXTRA_DIFFICULTY, difficulty);
            intent.putExtra(GameActivity.EXTRA_MUSIC_ENABLED, music.isChecked());
            activity.startActivity(intent);
        });
    }
    public enum Difficulty {
        EASY, NORMAL, HARD
    }
}
