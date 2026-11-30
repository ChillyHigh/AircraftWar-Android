package edu.hitsz.DAO;

import java.util.List;

public interface UserDataDao {

    /**
     * 查询当前难度的全部成绩，按分数降序、ID 升序返回。
     *
     * @return 成绩列表，空榜返回空列表
     */
    List<UserData> getAllUserData();

    /**
     * 新增一条成绩并持久化。
     *
     * @param userData 待保存的成绩
     */
    void addUserData(UserData userData);

    /**
     * 删除当前难度下指定 ID 的一条成绩。
     *
     * @param id 记录 ID
     */
    void deleteUserData(int id);

    /**
     * 释放资源。
     */
    void close();
}
