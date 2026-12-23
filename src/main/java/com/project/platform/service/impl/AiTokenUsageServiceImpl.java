package com.project.platform.service.impl;

import com.project.platform.entity.AiTokenUsage;
import com.project.platform.entity.AiTokenUsage.BizType;
import com.project.platform.mapper.AiTokenUsageMapper;
import com.project.platform.service.AiTokenUsageService;
import com.project.platform.vo.TokenUsageRowVO;
import com.project.platform.vo.TokenUsageSummaryVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * AI Token 消耗统计服务实现
 */
@Slf4j
@Service
public class AiTokenUsageServiceImpl implements AiTokenUsageService {

    private final AiTokenUsageMapper aiTokenUsageMapper;

    public AiTokenUsageServiceImpl(AiTokenUsageMapper aiTokenUsageMapper) {
        this.aiTokenUsageMapper = aiTokenUsageMapper;
    }

    @Override
    public void record(Integer userId, String operationId, String bizType, String sessionId, String bizKey,
                       String modelName, Integer inputTokens, Integer outputTokens, Integer totalTokens) {
        try {
            AiTokenUsage usage = new AiTokenUsage();
            usage.setOperationId(operationId);
            usage.setUserId(userId);
            usage.setBizType(bizType);
            usage.setSessionId(sessionId);
            usage.setBizKey(bizKey);
            usage.setModelName(modelName);
            usage.setInputTokens(inputTokens == null ? 0 : inputTokens);
            usage.setOutputTokens(outputTokens == null ? 0 : outputTokens);
            usage.setTotalTokens(totalTokens == null ? 0 : totalTokens);
            // 本次操作内是第几次模型调用
            usage.setCallIndex(aiTokenUsageMapper.countByOperationId(operationId) + 1);
            aiTokenUsageMapper.insert(usage);
            log.debug("=== Token明细记录成功！operationId: {}, userId: {}, bizType: {}, input: {}, output: {}, total: {}",
                    operationId, userId, bizType, usage.getInputTokens(), usage.getOutputTokens(), usage.getTotalTokens());
        } catch (Exception e) {
            // 统计失败绝不能影响主业务流程
            log.error("=== Token明细记录失败！operationId: {}, userId: {}", operationId, userId, e);
        }
    }

    @Override
    public TokenUsageSummaryVO getSummary(Integer userId) {
        TokenUsageSummaryVO summary = aiTokenUsageMapper.selectSummary(userId);
        if (summary == null) {
            summary = new TokenUsageSummaryVO();
        }
        long todayTokens = aiTokenUsageMapper.selectTodayTokens(userId, LocalDateTime.of(LocalDate.now(), LocalTime.MIN));
        summary.setTodayTokens(todayTokens);
        long opCount = summary.getOperationCount() == null ? 0L : summary.getOperationCount();
        long total = summary.getTotalTokens() == null ? 0L : summary.getTotalTokens();
        summary.setAvgTokensPerOperation(opCount > 0 ? total / opCount : 0L);
        return summary;
    }

    @Override
    public List<TokenUsageRowVO> getByBizType(Integer userId) {
        List<TokenUsageRowVO> rows = aiTokenUsageMapper.selectByBizType(userId);
        rows.forEach(row -> row.setBizTypeName(resolveBizTypeName(row.getBizType())));
        return rows;
    }

    @Override
    public List<TokenUsageRowVO> getBySession(Integer userId) {
        return aiTokenUsageMapper.selectBySession(userId);
    }

    @Override
    public List<TokenUsageRowVO> getByDay(Integer userId, int days) {
        LocalDateTime start = LocalDateTime.of(LocalDate.now().minusDays(days - 1L), LocalTime.MIN);
        return aiTokenUsageMapper.selectByDay(userId, start);
    }

    @Override
    public List<TokenUsageRowVO> getOperations(Integer userId, String bizType, int limit) {
        List<TokenUsageRowVO> rows = aiTokenUsageMapper.selectOperations(userId, bizType, limit);
        rows.forEach(row -> {
            row.setBizTypeName(resolveBizTypeName(row.getBizType()));
            row.setLabel(row.getBizTypeName());
        });
        return rows;
    }

    @Override
    public List<TokenUsageRowVO> getByModel(Integer userId) {
        return aiTokenUsageMapper.selectByModel(userId);
    }

    @Override
    public TokenUsageRowVO getByBizKey(Integer userId, String bizKey) {
        return aiTokenUsageMapper.selectByBizKey(userId, bizKey);
    }

    /** 业务类型编码 -> 展示名 */
    private String resolveBizTypeName(String bizType) {
        if (bizType == null) {
            return "未知";
        }
        for (BizType type : BizType.values()) {
            if (type.name().equalsIgnoreCase(bizType)) {
                return type.getDisplayName();
            }
        }
        return bizType;
    }
}
