package com.example.management.memory;

import com.example.management.model.Message;
import com.example.management.model.Session;
import java.util.List;

/**
 * 记忆管理器接口
 * 定义短期记忆和长期记忆的统一操作
 */
public interface MemoryManager {

    // ==================== 短期记忆（内存） ====================

    /**
     * 保存到短期记忆
     *
     * @param key   键
     * @param value 值
     */
    void saveShortTerm(String key, Object value);

    /**
     * 获取短期记忆
     *
     * @param key 键
     * @return 值
     */
    Object getShortTerm(String key);

    /**
     * 清空短期记忆
     */
    void clearShortTerm();

    // ==================== 长期记忆（压缩文件） ====================

    /**
     * 归档会话到压缩文件
     *
     * @param session 会话对象
     */
    void archiveSession(Session session);

    /**
     * 从压缩文件恢复会话
     *
     * @param sessionId 会话ID
     * @return 会话对象，不存在返回null
     */
    Session restoreSession(String sessionId);

    /**
     * 列出所有已归档的会话ID
     *
     * @return 会话ID列表
     */
    List<String> listArchivedSessions();

    /**
     * 删除归档会话
     *
     * @param sessionId 会话ID
     */
    void deleteArchivedSession(String sessionId);

    // ==================== 长期记忆（向量数据库） ====================

    /**
     * 保存消息到向量数据库
     *
     * @param sessionId 会话ID
     * @param message   消息对象
     */
    void saveToVector(String sessionId, Message message);

    /**
     * 批量保存消息到向量数据库
     *
     * @param sessionId 会话ID
     * @param messages  消息列表
     */
    void saveBatchToVector(String sessionId, List<Message> messages);

    /**
     * 语义检索相似消息
     *
     * @param query 查询文本
     * @param topK  返回数量
     * @return 相似消息列表
     */
    List<Message> searchSimilar(String query, int topK);

    /**
     * 按会话检索消息
     *
     * @param sessionId 会话ID
     * @param limit     返回数量限制
     * @return 消息列表
     */
    List<Message> searchBySession(String sessionId, int limit);

    /**
     * 删除会话的所有向量
     *
     * @param sessionId 会话ID
     */
    void deleteBySession(String sessionId);

    /**
     * 获取向量总数
     *
     * @return 记录数量
     */
    long vectorCount();
}
