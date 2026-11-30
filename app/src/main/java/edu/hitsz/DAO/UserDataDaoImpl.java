package edu.hitsz.DAO;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * 排行榜数据访问实现（SQLite）。
 *
 * <p>每个实例对应一个难度；查询走数据库排序（分数降序、ID 升序），
 * 新增与删除各自完成持久化，资源由 {@link #close()} 释放。</p>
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
        ContentValues values = new ContentValues();
        values.put("difficulty", difficulty);
        values.put("_id", userData.getId());
        values.put("username", userData.getUsername());
        values.put("score", userData.getScore());
        values.put("time", userData.getTime());
        helper.getWritableDatabase().insertOrThrow("rank", null, values);
    }

    @Override
    public void deleteUserData(int id) {
        helper.getWritableDatabase().delete("rank",
                "difficulty = ? AND _id = ?",
                new String[]{difficulty, String.valueOf(id)});
    }

    @Override
    public void close() {
        helper.close();
    }
}
