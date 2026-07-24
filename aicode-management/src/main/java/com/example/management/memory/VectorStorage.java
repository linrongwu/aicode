package com.example.management.memory;

import com.example.management.model.Message;
import java.util.List;

/**
 * 向量存储接口
 * 定义向量数据库的操作
 */
public interface VectorStorage {

    /**
     * 保存消息到向量数据库
     *
     * @param sessionId 会话ID
     * @param message   消息对象
     */
    void save(String sessionId, Message message);

    /**
     * 批量保存消息
     *
     * @param sessionId 会话ID
     * @param messages  消息列表
     */
    void saveBatch(String sessionId, List<Message> messages);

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
    long count();
}
