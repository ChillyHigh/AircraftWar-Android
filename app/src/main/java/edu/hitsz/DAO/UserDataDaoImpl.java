package edu.hitsz.DAO;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * 排行榜数据访问实现（SQLite）。
 *
 * <p>实验四：原文本文件读写实现替换为 SQLite。当前步骤只确定接口与构造方法；
 * 表结构在步骤 3 建立，查询与资源管理在步骤 4 实现，写入与删除在步骤 5 实现。</p>
 */
public class UserDataDaoImpl implements UserDataDao {

    /**
     * 应用级 Context，后续用于创建数据库帮助类。
     */
    private final Context appContext;

    /**
     * 当前榜单对应的难度：easy、normal、hard。
     */
    private final String difficulty;

    public UserDataDaoImpl(Context context, String difficulty) {
        this.appContext = context.getApplicationContext();
        this.difficulty = difficulty;
    }

    @Override
    public List<UserData> getAllUserData() {
        // TODO 步骤 4：查询当前难度记录，按 score DESC, _id ASC 排序
        return new ArrayList<>();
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
        // TODO 步骤 4：关闭 RankDbHelper
    }
}
