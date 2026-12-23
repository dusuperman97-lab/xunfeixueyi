package com.project.platform.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI Token 消耗明细实体
 * <p>
 * 每一行代表一次大模型调用的真实 token 消耗，来源于模型响应的 usage 字段。
 * 同一次业务操作（如一次对话、一次生成课程）中的多轮模型调用共享同一个 operationId，
 * 通过 SUM 聚合即可得到"一次操作消耗了多少 token"。
 * </p>
 */
@Data
public class AiTokenUsage {
    private Long id;
    /** 业务操作ID，同一次操作的多轮模型调用共享此ID */
    private String operationId;
    /** 用户ID */
    private Integer userId;
    /** 业务类型：CHAT/PPT/MINDMAP/RESOURCE/IMMERSIVE_COURSE/VIRTUAL_TEACHER */
    private String bizType;
    /** 会话ID(memoryId)，对话类业务有值 */
    private String sessionId;
    /** 业务细键：小节生成时存 sectionId，用于按小节统计 token */
    private String bizKey;
    /** 模型名称，如 qwen-plus / deepseek-chat */
    private String modelName;
    /** 输入token数 */
    private Integer inputTokens;
    /** 输出token数 */
    private Integer outputTokens;
    /** 总token数 */
    private Integer totalTokens;
    /** 本次操作内的第几次模型调用 */
    private Integer callIndex;
    /** 调用时间 */
    private LocalDateTime createTime;

    /** 业务类型枚举，复用 AiToolUsage 的展示名称口径 */
    public enum BizType {
        CHAT("大模型对话"),
        PPT("PPT生成"),
        MINDMAP("思维导图生成"),
        RESOURCE("资源推荐"),
        IMMERSIVE_COURSE("沉浸式课程学习"),
        VIRTUAL_TEACHER("虚拟数字人教师");

        private final String displayName;

        BizType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
