package edu.hitsz.ctrl;

import android.app.Activity;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import edu.hitsz.DAO.UserData;
import edu.hitsz.DAO.UserDataDao;
import edu.hitsz.R;
import edu.hitsz.adapter.RankAdapter;

public class rankPageCtrl {
    private final Activity activity;
    private final UserDataDao dao;
    private final int currentScore;
    private final List<UserData> data = new ArrayList<>();
    private final RankAdapter adapter;
    private AlertDialog currentDialog;

    public rankPageCtrl(Activity activity, UserDataDao dao,
                        int score, String difficulty) {
        this.activity = activity;
        this.dao = dao;
        currentScore = score;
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
        refreshRankList();
    }

    private void refreshRankList() {
        data.clear();
        data.addAll(dao.getAllUserData());
        adapter.notifyDataSetChanged();
    }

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
            String time = LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            dao.addUserData(new UserData(id, name, currentScore, time));
            refreshRankList();
            dialog.dismiss();
        });
    }

    private void confirmDelete(UserData item) {
        currentDialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.rank_delete)
                .setMessage(activity.getString(R.string.rank_delete_message,
                        item.getUsername(), item.getScore()))
                .setPositiveButton(R.string.rank_delete, (dialog, which) -> {
                    dao.deleteUserData(item.getId());
                    refreshRankList();
                })
                .setNegativeButton(R.string.rank_cancel, null)
                .show();
    }

    public void dismissDialog() {
        if (currentDialog != null) {
            currentDialog.dismiss();
        }
    }
}
