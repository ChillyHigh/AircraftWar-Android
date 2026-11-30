package edu.hitsz;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import edu.hitsz.DAO.UserDataDao;
import edu.hitsz.DAO.UserDataDaoImpl;
import edu.hitsz.ctrl.rankPageCtrl;

public class RankActivity extends AppCompatActivity {
    public static final String EXTRA_SCORE = "score";
    public static final String EXTRA_DIFFICULTY = "difficulty";

    private UserDataDao dao;
    private rankPageCtrl controller;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rank);
        View root = findViewById(R.id.rank_root);
        int left = root.getPaddingLeft();
        int top = root.getPaddingTop();
        int right = root.getPaddingRight();
        int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(left + bars.left, top + bars.top,
                    right + bars.right, bottom + bars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);

        int score = getIntent().getIntExtra(EXTRA_SCORE, 0);
        String difficulty = getIntent().getStringExtra(EXTRA_DIFFICULTY);
        dao = new UserDataDaoImpl(getApplicationContext(), difficulty);
        controller = new rankPageCtrl(this, dao, score, difficulty);
        if (savedInstanceState == null) {
            controller.showNameDialog();
        }
    }

    @Override
    protected void onDestroy() {
        controller.dismissDialog();
        dao.close();
        super.onDestroy();
    }
}
