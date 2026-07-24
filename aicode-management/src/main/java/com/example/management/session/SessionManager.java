package com.example.management.session;

import com.example.management.model.Message;
import com.example.management.model.Session;
import java.util.List;

/**
 * 会话管理器接口
 * 管理会话的生命周期和消息历史
 */
public interface SessionManager {

    /**
     * 创建新会话
     *
     * @param name 会话名称
     * @return 创建的会话
     */
    Session createSession(String name);

    /**
     * 切换到指定会话
     *
     * @param sessionId 会话ID
     */
    void switchSession(String sessionId);

    /**
     * 获取当前会话
     *
     * @return 当前会话
     */
    Session getCurrentSession();

    /**
     * 删除会话
     *
     * @param sessionId 会话ID
     */
    void deleteSession(String sessionId);

    /**
     * 获取所有活跃会话
     *
     * @return 会话列表
     */
    List<Session> getAllSessions();

    /**
     * 获取会话历史
     *
     * @param sessionId 会话ID
     * @return 消息列表
     */
    List<Message> getSessionHistory(String sessionId);

    /**
     * 添加消息到历史
     *
     * @param message 消息对象
     */
    void addMessageToHistory(Message message);

    /**
     * 清空会话历史
     *
     * @param sessionId 会话ID
     */
    void clearHistory(String sessionId);

    /**
     * 归档会话（保存到长期存储）
     *
     * @param sessionId 会话ID
     */
    void archiveSession(String sessionId);

    /**
     * 恢复会话（从长期存储加载）
     *
     * @param sessionId 会话ID
     * @return 恢复的会话
     */
    Session restoreSession(String sessionId);

    /**
     * 搜索相关消息
     *
     * @param query 查询文本
     * @param topK  返回数量
     * @return 相似消息列表
     */
    List<Message> searchSimilar(String query, int topK);
}
