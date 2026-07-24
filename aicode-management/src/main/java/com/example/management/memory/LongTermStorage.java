package com.example.management.memory;

import com.example.management.model.Session;
import java.util.List;

/**
 * 长期存储接口
 * 定义压缩文件存储的操作
 */
public interface LongTermStorage {

    /**
     * 归档会话
     *
     * @param session 会话对象
     */
    void archiveSession(Session session);

    /**
     * 恢复会话
     *
     * @param sessionId 会话ID
     * @return 会话对象
     */
    Session restoreSession(String sessionId);

    /**
     * 列出所有已归档的会话ID
     *
     * @return 会话ID列表
     */
    List<String> listArchivedSessions();

    /**
     * 删除会话
     *
     * @param sessionId 会话ID
     */
    void deleteSession(String sessionId);
}
