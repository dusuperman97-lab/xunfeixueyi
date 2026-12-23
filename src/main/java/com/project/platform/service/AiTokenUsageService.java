package com.project.platform.service;

import com.project.platform.vo.TokenUsageRowVO;
import com.project.platform.vo.TokenUsageSummaryVO;

import java.util.List;

/**
 * AI Token 消耗统计服务
 */
public interface AiTokenUsageService {

    /**
     * 记录一次模型调用的 token 消耗
     *
     * @param userId        用户ID
     * @param operationId   业务操作ID
     * @param bizType       业务类型
     * @param sessionId     会话ID（可为空）
     * @param bizKey        业务细键（小节ID，可为空）
     * @param modelName     模型名称
     * @param inputTokens   输入token
     * @param outputTokens  输出token
     * @param totalTokens   总token
     */
    void record(Integer userId, String operationId, String bizType, String sessionId, String bizKey,
                String modelName, Integer inputTokens, Integer outputTokens, Integer totalTokens);

    /** 总览 */
    TokenUsageSummaryVO getSummary(Integer userId);

    /** 按业务场景聚合 */
    List<TokenUsageRowVO> getByBizType(Integer userId);

    /** 按会话聚合 */
    List<TokenUsageRowVO> getBySession(Integer userId);

    /** 按日期聚合（近 days 天） */
    List<TokenUsageRowVO> getByDay(Integer userId, int days);

    /** 按业务操作聚合（单次明细） */
    List<TokenUsageRowVO> getOperations(Integer userId, String bizType, int limit);

    /** 按模型聚合 */
    List<TokenUsageRowVO> getByModel(Integer userId);

    /** 按业务细键（小节ID）查询 token 消耗 */
    TokenUsageRowVO getByBizKey(Integer userId, String bizKey);
}
