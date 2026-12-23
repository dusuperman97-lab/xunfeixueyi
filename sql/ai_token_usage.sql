-- ============================================================
-- AI Token 消耗统计表
-- 用途：记录每一次大模型调用的真实 token 消耗（来自模型响应 usage）
-- 粒度：每一行 = 一次模型调用；同一次业务操作共享 operation_id
--       （如"生成一节课程"会多次调用模型，用 operation_id 聚合求和）
-- 统计维度：按用户 / 业务场景 / 会话 / 日期
-- ============================================================

CREATE TABLE IF NOT EXISTS ai_token_usage (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    operation_id    VARCHAR(64)  NOT NULL                COMMENT '业务操作ID，同一次操作的多轮模型调用共享此ID',
    user_id         INT          NOT NULL                COMMENT '用户ID',
    biz_type        VARCHAR(32)  NOT NULL                COMMENT '业务类型：CHAT/PPT/MINDMAP/RESOURCE/IMMERSIVE_COURSE/VIRTUAL_TEACHER',
    session_id      VARCHAR(128) DEFAULT NULL           COMMENT '会话ID(memoryId)，对话类业务有值',
    biz_key         VARCHAR(128) DEFAULT NULL           COMMENT '业务细键：小节生成时存 sectionId，用于按小节统计token',
    model_name      VARCHAR(64)  DEFAULT NULL           COMMENT '模型名称，如 qwen-plus / deepseek-chat',
    input_tokens    INT          NOT NULL DEFAULT 0      COMMENT '输入token数(prompt)',
    output_tokens   INT          NOT NULL DEFAULT 0      COMMENT '输出token数(completion)',
    total_tokens    INT          NOT NULL DEFAULT 0      COMMENT '总token数',
    call_index      INT          NOT NULL DEFAULT 1      COMMENT '本次操作内的第几次模型调用',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '调用时间',
    PRIMARY KEY (id),
    INDEX idx_user_id (user_id),
    INDEX idx_operation_id (operation_id),
    INDEX idx_biz_type (biz_type),
    INDEX idx_session_id (session_id),
    INDEX idx_biz_key (biz_key),
    INDEX idx_create_time (create_time),
    INDEX idx_user_biz_time (user_id, biz_type, create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = 'AI Token消耗统计明细表';
