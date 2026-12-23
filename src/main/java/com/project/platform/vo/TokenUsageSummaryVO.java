package com.project.platform.vo;

import lombok.Data;

/**
 * Token 消耗总览 VO
 */
@Data
public class TokenUsageSummaryVO {
    /** 累计总token */
    private Long totalTokens = 0L;
    /** 累计输入token */
    private Long inputTokens = 0L;
    /** 累计输出token */
    private Long outputTokens = 0L;
    /** 模型调用总次数 */
    private Long callCount = 0L;
    /** 业务操作总次数（去重 operation_id） */
    private Long operationCount = 0L;
    /** 今日总token */
    private Long todayTokens = 0L;
    /** 单次操作平均token */
    private Long avgTokensPerOperation = 0L;
}
