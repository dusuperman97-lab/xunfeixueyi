package com.project.platform.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Token 统计聚合行 VO
 * <p>
 * 既用于业务场景/会话/日期维度的聚合统计，也用于单次操作的明细汇总。
 * </p>
 */
@Data
public class TokenUsageRowVO {
    /** 业务类型 */
    private String bizType;
    /** 业务类型展示名 */
    private String bizTypeName;
    /** 会话ID（按会话统计时有值） */
    private String sessionId;
    /** 业务操作ID（按单次操作统计时有值） */
    private String operationId;
    /** 业务细键（小节ID，按小节统计时有值） */
    private String bizKey;
    /** 模型名称（按模型统计时有值） */
    private String modelName;
    /** 日期（按天统计时有值，格式 yyyy-MM-dd） */
    private String statDate;
    /** 操作/分组名称（前端展示用） */
    private String label;
    /** 模型调用次数 */
    private Integer callCount;
    /** 业务操作次数（去重 operation_id） */
    private Long operationCount;
    /** 输入token合计 */
    private Long inputTokens;
    /** 输出token合计 */
    private Long outputTokens;
    /** 总token合计 */
    private Long totalTokens;
    /** 发生时间（明细用） */
    private LocalDateTime createTime;
}
