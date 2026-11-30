package edu.hitsz.DAO;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * 排行榜数据访问实现（SQLite）。
 *
 * <p>每个实例对应一个难度；查询走数据库排序（分数降序、ID 升序），
 * 资源由 {@link #close()} 释放。写入与删除在后续步骤实现。</p>
 */
public class UserDataDaoImpl implements UserDataDao {

    private final RankDbHelper helper;

    /**
     * 当前榜单对应的难度：easy、normal、hard。
     */
    private final String difficulty;

    public UserDataDaoImpl(Context context, String difficulty) {
        this.helper = new RankDbHelper(context);
        this.difficulty = difficulty;
    }

    @Override
    public List<UserData> getAllUserData() {
        SQLiteDatabase db = helper.getReadableDatabase();
        List<UserData> result = new ArrayList<>();
        try (Cursor cursor = db.query("rank",
                new String[]{"_id", "username", "score", "time"},
                "difficulty = ?", new String[]{difficulty},
                null, null, "score DESC, _id ASC")) {
            while (cursor.moveToNext()) {
                result.add(new UserData(cursor.getInt(0), cursor.getString(1),
                        cursor.getInt(2), cursor.getString(3)));
            }
        }
        return result;
    }

    @Override
    public void addUserData(UserData userData) {
        // TODO 步骤 5：插入一条成绩
    }

    @Override
    public void deleteUserData(int id) {
        // TODO 步骤 5：按 difficulty + _id 删除
    }

    @Override
    public void close() {
        helper.close();
    }
}
