package com.project.platform.mapper;

import com.project.platform.entity.AiTokenUsage;
import com.project.platform.vo.TokenUsageRowVO;
import com.project.platform.vo.TokenUsageSummaryVO;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI Token 消耗统计 Mapper
 */
@Mapper
public interface AiTokenUsageMapper {

    /** 插入一条模型调用 token 明细 */
    int insert(AiTokenUsage usage);

    /** 查询某次业务操作已有多少条明细（用于计算 call_index） */
    @Select("SELECT COUNT(*) FROM ai_token_usage WHERE operation_id = #{operationId}")
    int countByOperationId(@Param("operationId") String operationId);

    /** 总览汇总（全部时间） */
    @Select("SELECT COALESCE(SUM(total_tokens),0) AS totalTokens, " +
            "COALESCE(SUM(input_tokens),0) AS inputTokens, " +
            "COALESCE(SUM(output_tokens),0) AS outputTokens, " +
            "COALESCE(COUNT(*),0) AS callCount, " +
            "COALESCE(COUNT(DISTINCT operation_id),0) AS operationCount " +
            "FROM ai_token_usage WHERE user_id = #{userId}")
    TokenUsageSummaryVO selectSummary(@Param("userId") Integer userId);

    /** 今日 token 消耗 */
    @Select("SELECT COALESCE(SUM(total_tokens),0) FROM ai_token_usage " +
            "WHERE user_id = #{userId} AND create_time >= #{todayStart}")
    long selectTodayTokens(@Param("userId") Integer userId, @Param("todayStart") LocalDateTime todayStart);

    /** 按业务场景聚合 */
    @Select("SELECT biz_type AS bizType, " +
            "COALESCE(SUM(input_tokens),0) AS inputTokens, " +
            "COALESCE(SUM(output_tokens),0) AS outputTokens, " +
            "COALESCE(SUM(total_tokens),0) AS totalTokens, " +
            "COALESCE(COUNT(*),0) AS callCount, " +
            "COALESCE(COUNT(DISTINCT operation_id),0) AS operationCount " +
            "FROM ai_token_usage WHERE user_id = #{userId} " +
            "GROUP BY biz_type ORDER BY totalTokens DESC")
    List<TokenUsageRowVO> selectByBizType(@Param("userId") Integer userId);

    /** 按会话聚合（对话场景） */
    @Select("SELECT session_id AS sessionId, " +
            "COALESCE(SUM(total_tokens),0) AS totalTokens, " +
            "COALESCE(SUM(input_tokens),0) AS inputTokens, " +
            "COALESCE(SUM(output_tokens),0) AS outputTokens, " +
            "COALESCE(COUNT(*),0) AS callCount, " +
            "MAX(create_time) AS createTime " +
            "FROM ai_token_usage WHERE user_id = #{userId} AND session_id IS NOT NULL " +
            "GROUP BY session_id ORDER BY createTime DESC")
    List<TokenUsageRowVO> selectBySession(@Param("userId") Integer userId);

    /** 按日期聚合（近 N 天趋势） */
    @Select("SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS statDate, " +
            "COALESCE(SUM(input_tokens),0) AS inputTokens, " +
            "COALESCE(SUM(output_tokens),0) AS outputTokens, " +
            "COALESCE(SUM(total_tokens),0) AS totalTokens, " +
            "COALESCE(COUNT(*),0) AS callCount " +
            "FROM ai_token_usage WHERE user_id = #{userId} AND create_time >= #{startTime} " +
            "GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d') ORDER BY statDate ASC")
    List<TokenUsageRowVO> selectByDay(@Param("userId") Integer userId, @Param("startTime") LocalDateTime startTime);

    /** 按业务操作聚合（单次操作明细：一次对话/一节课消耗多少） */
    @Select("<script>" +
            "SELECT operation_id AS operationId, biz_type AS bizType, " +
            "session_id AS sessionId, model_name AS modelName, " +
            "COALESCE(SUM(input_tokens),0) AS inputTokens, " +
            "COALESCE(SUM(output_tokens),0) AS outputTokens, " +
            "COALESCE(SUM(total_tokens),0) AS totalTokens, " +
            "COALESCE(COUNT(*),0) AS callCount, " +
            "MAX(create_time) AS createTime " +
            "FROM ai_token_usage WHERE user_id = #{userId} " +
            "<if test='bizType != null and bizType != \"\"'> AND biz_type = #{bizType} </if> " +
            "GROUP BY operation_id, biz_type, session_id, model_name " +
            "ORDER BY createTime DESC LIMIT #{limit}" +
            "</script>")
    List<TokenUsageRowVO> selectOperations(@Param("userId") Integer userId,
                                           @Param("bizType") String bizType,
                                           @Param("limit") Integer limit);

    /** 按模型聚合 */
    @Select("SELECT model_name AS modelName, " +
            "COALESCE(SUM(total_tokens),0) AS totalTokens, " +
            "COALESCE(COUNT(*),0) AS callCount " +
            "FROM ai_token_usage WHERE user_id = #{userId} AND model_name IS NOT NULL " +
            "GROUP BY model_name ORDER BY totalTokens DESC")
    List<TokenUsageRowVO> selectByModel(@Param("userId") Integer userId);

    /** 按业务细键（小节ID）聚合 token，用于每小节消耗统计 */
    @Select("SELECT biz_key AS bizKey, " +
            "COALESCE(SUM(input_tokens),0) AS inputTokens, " +
            "COALESCE(SUM(output_tokens),0) AS outputTokens, " +
            "COALESCE(SUM(total_tokens),0) AS totalTokens, " +
            "COALESCE(COUNT(*),0) AS callCount " +
            "FROM ai_token_usage WHERE user_id = #{userId} AND biz_key = #{bizKey} " +
            "GROUP BY biz_key")
    TokenUsageRowVO selectByBizKey(@Param("userId") Integer userId, @Param("bizKey") String bizKey);
}
