package edu.hitsz;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.UUID;

import edu.hitsz.DAO.UserDataDao;
import edu.hitsz.DAO.UserDataDaoImpl;
import edu.hitsz.ctrl.rankPageCtrl;
import edu.hitsz.network.RankApi;

/**
 * 排行榜页面：本地 SQLite 榜 + 云端榜。
 *
 * <p>进入时读取 score、difficulty、mode（缺省 single）；首次创建生成 submissionId，
 * 并通过 savedInstanceState 保存，Activity 重建后沿用同一编号与上传状态。</p>
 */
public class RankActivity extends AppCompatActivity {
    public static final String EXTRA_SCORE = "score";
    public static final String EXTRA_DIFFICULTY = "difficulty";
    public static final String EXTRA_MODE = "mode";

    private static final String STATE_SUBMISSION_ID = "state_submission_id";
    private static final String STATE_USERNAME = "state_username";
    private static final String STATE_TIME = "state_time";
    private static final String STATE_UPLOADED = "state_uploaded";
    private static final String STATE_CLOUD = "state_cloud";

    private UserDataDao dao;
    private RankApi rankApi;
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
        String mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) {
            mode = "single";
        }

        // 同一局（含 Activity 重建）沿用同一个 submissionId；新进入页面才生成新的
        String submissionId;
        if (savedInstanceState == null) {
            submissionId = UUID.randomUUID().toString();
        } else {
            submissionId = savedInstanceState.getString(STATE_SUBMISSION_ID,
                    UUID.randomUUID().toString());
        }

        dao = new UserDataDaoImpl(getApplicationContext(), difficulty);
        rankApi = new RankApi();
        controller = new rankPageCtrl(this, dao, rankApi, score, difficulty, mode, submissionId);

        if (savedInstanceState == null) {
            // 首次进入：仍走姓名录入流程
            controller.showNameDialog();
        } else {
            // 重建：恢复本局姓名/时间/上传状态与当前榜单来源，不再重复弹姓名框
            controller.restoreUploadState(
                    savedInstanceState.getString(STATE_USERNAME),
                    savedInstanceState.getString(STATE_TIME),
                    savedInstanceState.getBoolean(STATE_UPLOADED));
            controller.selectCloud(savedInstanceState.getBoolean(STATE_CLOUD));
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (controller != null) {
            outState.putString(STATE_SUBMISSION_ID, controller.getSubmissionId());
            outState.putString(STATE_USERNAME, controller.getUsername());
            outState.putString(STATE_TIME, controller.getTime());
            outState.putBoolean(STATE_UPLOADED, controller.isUploaded());
            outState.putBoolean(STATE_CLOUD, controller.isCloudSelected());
        }
    }

    @Override
    protected void onDestroy() {
        controller.dismissDialog();    // 1. 结束页面对话框
        rankApi.cancel();              // 2. 取消本页请求，丢弃后续页面回调
        controller = null;             // 3. 清理页面对回调的引用
        dao.close();                   // 4. 关闭本地数据库
        super.onDestroy();
    }
}
