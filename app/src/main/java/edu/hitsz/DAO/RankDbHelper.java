package edu.hitsz.DAO;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * 排行榜数据库帮助类。
 *
 * <p>数据库文件为 rank.db，版本 1；表 rank 中一行对应一局成绩。
 * difficulty 与 _id 组成主键，使不同难度可以分别使用自己的 ID。</p>
 */
public class RankDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "rank.db";
    private static final int DATABASE_VERSION = 1;

    public RankDbHelper(Context context) {
        super(context.getApplicationContext(), DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE rank ("
                + "difficulty TEXT NOT NULL,"
                + "_id INTEGER NOT NULL,"
                + "username TEXT NOT NULL,"
                + "score INTEGER NOT NULL,"
                + "time TEXT NOT NULL,"
                + "PRIMARY KEY (difficulty, _id))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 后续表结构版本的迁移语句在此编写，保留已有成绩。
    }
}
