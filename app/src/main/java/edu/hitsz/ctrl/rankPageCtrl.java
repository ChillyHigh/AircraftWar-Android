package edu.hitsz.ctrl;

import android.app.Activity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import edu.hitsz.DAO.UserData;
import edu.hitsz.DAO.UserDataDao;
import edu.hitsz.R;
import edu.hitsz.adapter.RankAdapter;
import edu.hitsz.network.RankApi;

/**
 * 排行榜页面控制器：
 * 本地榜 / 云榜切换、本局成绩上传、姓名录入（写本地 SQLite）与本地删除。
 */
public class rankPageCtrl {
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Activity activity;
    private final UserDataDao dao;
    private final RankApi rankApi;
    private final int currentScore;
    private final String difficulty;
    private final String mode;
    private final String submissionId;
    private final List<UserData> data = new ArrayList<>();
    private final RankAdapter adapter;
    private final RadioGroup sourceGroup;
    private final Button uploadButton;
    private final TextView cloudHint;
    private AlertDialog currentDialog;

    /** 本局保存的姓名、时间，姓名保存成功后才有值，供上传使用。 */
    private String username;
    private String time;
    private boolean uploading;
    private boolean uploaded;

    /**
     * 兼容旧调用（正式参数接入前）；默认 mode = single，submissionId 自动生成。
     */
    public rankPageCtrl(Activity activity, UserDataDao dao,
                        int score, String difficulty) {
        this(activity, dao, new RankApi(), score, difficulty,
                "single", UUID.randomUUID().toString());
    }

    public rankPageCtrl(Activity activity, UserDataDao dao, RankApi rankApi,
                        int score, String difficulty, String mode, String submissionId) {
        this.activity = activity;
        this.dao = dao;
        this.rankApi = rankApi;
        currentScore = score;
        this.difficulty = difficulty;
        this.mode = mode == null ? "single" : mode;
        this.submissionId = submissionId;

        int difficultyText;
        switch (difficulty) {
            case "easy":
                difficultyText = R.string.rank_difficulty_easy;
                break;
            case "normal":
                difficultyText = R.string.rank_difficulty_normal;
                break;
            case "hard":
                difficultyText = R.string.rank_difficulty_hard;
                break;
            default:
                throw new IllegalArgumentException(difficulty);
        }
        TextView summary = activity.findViewById(R.id.rank_summary);
        summary.setText(activity.getString(R.string.rank_summary, score));
        TextView subtitle = activity.findViewById(R.id.rank_difficulty);
        subtitle.setText(difficultyText);

        ListView list = activity.findViewById(R.id.rank_list);
        adapter = new RankAdapter(activity, data, this::confirmDelete);
        list.setAdapter(adapter);

        sourceGroup = activity.findViewById(R.id.rank_source_group);
        uploadButton = activity.findViewById(R.id.rank_upload);
        cloudHint = activity.findViewById(R.id.rank_cloud_hint);

        uploadButton.setOnClickListener(view -> uploadCurrentScore());
        updateUploadButton();

        sourceGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rank_cloud) {
                showCloud();
            } else {
                showLocal();
            }
        });

        refreshLocal();
    }

    // ------------------------------------------------------------------
    // 本地榜 / 云榜切换
    // ------------------------------------------------------------------

    private boolean isCloudSelected() {
        return sourceGroup.getCheckedRadioButtonId() == R.id.rank_cloud;
    }

    private void showLocal() {
        adapter.setCloudMode(false);
        cloudHint.setVisibility(View.GONE);
        refreshLocal();
    }

    private void showCloud() {
        adapter.setCloudMode(true);
        cloudHint.setVisibility(View.VISIBLE);
        cloudHint.setText(activity.getString(R.string.cloud_hint, getModeText()));
        queryCloud();
    }

    private String getModeText() {
        return activity.getString("battle".equals(mode)
                ? R.string.cloud_mode_battle : R.string.cloud_mode_single);
    }

    /** 读取本地 SQLite 成绩并刷新列表。 */
    private void refreshLocal() {
        data.clear();
        data.addAll(dao.getAllUserData());
        adapter.notifyDataSetChanged();
    }

    /** 查询当前难度 + 玩法的云榜；回调只在仍停留在云端时生效。 */
    private void queryCloud() {
        rankApi.query(difficulty, mode, new RankApi.QueryCallback() {
            @Override
            public void onSuccess(List<UserData> records) {
                if (!isCloudSelected()) {
                    return;
                }
                data.clear();
                data.addAll(records);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onFailure(String message) {
                if (!isCloudSelected()) {
                    return;
                }
                Toast.makeText(activity,
                        activity.getString(R.string.cloud_query_failed, message),
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ------------------------------------------------------------------
    // 姓名保存（本地 SQLite）+ 上传本局成绩
    // ------------------------------------------------------------------

    public void showNameDialog() {
        EditText input = new EditText(activity);
        input.setHint(R.string.rank_name_hint);
        input.setSingleLine(true);
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.rank_save)
                .setView(input)
                .setPositiveButton(R.string.rank_save, null)
                .setNegativeButton(R.string.rank_cancel, null)
                .create();
        currentDialog = dialog;
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                input.setError(activity.getString(R.string.rank_name_required));
                return;
            }
            int id = dao.getAllUserData().stream()
                    .mapToInt(UserData::getId).max().orElse(0) + 1;
            String now = LocalDateTime.now().format(TIME_FORMAT);
            dao.addUserData(new UserData(id, name, currentScore, now));
            // 记住本局的姓名、时间，供上传使用
            username = name;
            time = now;
            updateUploadButton();
            if (isCloudSelected()) {
                queryCloud();
            } else {
                refreshLocal();
            }
            dialog.dismiss();
        });
    }

    private void uploadCurrentScore() {
        if (uploading || uploaded || username == null) {
            return;
        }
        uploading = true;
        updateUploadButton();
        rankApi.upload(submissionId, username, currentScore,
                difficulty, mode, time, new RankApi.UploadCallback() {
                    @Override
                    public void onSuccess(UserData record) {
                        uploading = false;
                        uploaded = true;
                        updateUploadButton();
                        Toast.makeText(activity, R.string.cloud_upload_success,
                                Toast.LENGTH_SHORT).show();
                        if (isCloudSelected()) {
                            queryCloud();
                        }
                    }

                    @Override
                    public void onFailure(String message) {
                        uploading = false;
                        updateUploadButton();
                        Toast.makeText(activity,
                                activity.getString(R.string.cloud_upload_failed, message),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    /** 按钮三种状态：上传本局成绩（可点）/ 上传中 / 已上传。 */
    private void updateUploadButton() {
        if (uploaded) {
            uploadButton.setText(R.string.cloud_uploaded);
            uploadButton.setEnabled(false);
        } else if (uploading) {
            uploadButton.setText(R.string.cloud_uploading);
            uploadButton.setEnabled(false);
        } else {
            uploadButton.setText(R.string.cloud_upload);
            uploadButton.setEnabled(username != null);
        }
    }

    // ------------------------------------------------------------------
    // 本地删除（沿用原流程）
    // ------------------------------------------------------------------

    private void confirmDelete(UserData item) {
        currentDialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.rank_delete)
                .setMessage(activity.getString(R.string.rank_delete_message,
                        item.getUsername(), item.getScore()))
                .setPositiveButton(R.string.rank_delete, (dialog, which) -> {
                    dao.deleteUserData(item.getId());
                    refreshLocal();
                })
                .setNegativeButton(R.string.rank_cancel, null)
                .show();
    }

    public void dismissDialog() {
        if (currentDialog != null) {
            currentDialog.dismiss();
        }
    }

    // ------------------------------------------------------------------
    // 供 RankActivity 保存 / 恢复本局状态（savedInstanceState）
    // ------------------------------------------------------------------

    public String getUsername() {
        return username;
    }

    public String getTime() {
        return time;
    }

    public boolean isUploaded() {
        return uploaded;
    }

    public String getSubmissionId() {
        return submissionId;
    }

    public String getMode() {
        return mode;
    }

    /**
     * Activity 重建后恢复本局的上传状态（姓名/时间/是否已上传），不重新录入姓名。
     */
    public void restoreUploadState(String username, String time, boolean uploaded) {
        this.username = username;
        this.time = time;
        this.uploaded = uploaded;
        updateUploadButton();
    }

    /**
     * 恢复当前查看的榜单来源；会触发对应的本地读取或云端查询。
     */
    public void selectCloud(boolean cloud) {
        sourceGroup.check(cloud ? R.id.rank_cloud : R.id.rank_local);
    }
}
