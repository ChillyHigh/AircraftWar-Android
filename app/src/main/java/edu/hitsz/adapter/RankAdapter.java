package edu.hitsz.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import edu.hitsz.DAO.UserData;
import edu.hitsz.R;

import java.util.List;
import java.util.function.Consumer;

public class RankAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<UserData> data;
    private final Consumer<UserData> onDelete;

    /**
     * 显示模式：true 为云榜（隐藏删除按钮），false 为本地榜（显示删除按钮）。
     */
    private boolean cloudMode = false;

    public RankAdapter(Context context, List<UserData> data,
                       Consumer<UserData> onDelete) {
        inflater = LayoutInflater.from(context);
        this.data = data;
        this.onDelete = onDelete;
    }

    /**
     * 切换显示模式；行绑定时会按当前模式重新设置删除按钮的可见性。
     *
     * @param cloudMode true 云榜（只读，无删除），false 本地榜
     */
    public void setCloudMode(boolean cloudMode) {
        this.cloudMode = cloudMode;
    }

    @Override
    public int getCount() {
        return data.size();
    }

    @Override
    public UserData getItem(int position) {
        return data.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_rank, parent, false);
            holder = new ViewHolder();
            holder.position = convertView.findViewById(R.id.rank_position);
            holder.detail = convertView.findViewById(R.id.rank_detail);
            holder.score = convertView.findViewById(R.id.rank_score);
            holder.time = convertView.findViewById(R.id.rank_time);
            holder.delete = convertView.findViewById(R.id.rank_delete);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        UserData item = getItem(position);
        holder.position.setText(String.valueOf(position + 1));
        holder.detail.setText(item.getUsername());
        holder.score.setText(String.valueOf(item.getScore()));
        holder.time.setText(item.getTime());
        convertView.setBackgroundColor(position == 0
                ? Color.rgb(255, 243, 205) : Color.TRANSPARENT);
        // 每次绑定都设置可见性，避免行复用时模式不一致
        holder.delete.setVisibility(cloudMode ? View.GONE : View.VISIBLE);
        holder.delete.setOnClickListener(view -> {
            if (!cloudMode) {
                onDelete.accept(item);
            }
        });
        return convertView;
    }

    private static class ViewHolder {
        TextView position;
        TextView detail;
        TextView score;
        TextView time;
        Button delete;
    }
}
