package com.project.platform.listener;

import com.project.platform.context.TokenUsageContext;
import com.project.platform.entity.AiTokenUsage;
import com.project.platform.service.AiTokenUsageService;
import dev.langchain4j.model.chat.listener.ChatModelErrorContext;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelRequestContext;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Token 消耗采集监听器
 * <p>
 * 挂载到所有 ChatModel / StreamingChatModel Bean 上（由 TokenUsageListenerPostProcessor 完成）。
 * 每次模型调用完成时，从 ChatResponse.tokenUsage() 读取真实 token 数，
 * 关联当前业务上下文后写入 ai_token_usage 明细表。
 * </p>
 * <p>
 * 上下文通过两层传递保证可靠性：
 * 1. LangChain4j 的 attributes（onRequest -> onResponse 同一调用内传递，可跨线程）；
 * 2. TokenUsageContext 的 InheritableThreadLocal（双保险）。
 * </p>
 */
@Slf4j
@Component
public class TokenUsageListener implements ChatModelListener {

    /** attributes 中存放业务上下文的 key */
    private static final String ATTR_OPERATION_ID = "tokenUsage.operationId";
    private static final String ATTR_USER_ID = "tokenUsage.userId";
    private static final String ATTR_BIZ_TYPE = "tokenUsage.bizType";
    private static final String ATTR_SESSION_ID = "tokenUsage.sessionId";
    private static final String ATTR_BIZ_KEY = "tokenUsage.bizKey";

    @Resource
    private AiTokenUsageService aiTokenUsageService;

    @Override
    public void onRequest(ChatModelRequestContext requestContext) {
        try {
            Map<Object, Object> attributes = requestContext.attributes();
            if (attributes != null && TokenUsageContext.isPresent()) {
                attributes.put(ATTR_OPERATION_ID, TokenUsageContext.getOperationId());
                attributes.put(ATTR_USER_ID, TokenUsageContext.getUserId());
                attributes.put(ATTR_BIZ_TYPE, TokenUsageContext.getBizType());
                attributes.put(ATTR_SESSION_ID, TokenUsageContext.getSessionId());
                attributes.put(ATTR_BIZ_KEY, TokenUsageContext.getBizKey());
            }
        } catch (Exception e) {
            log.warn("=== Token统计 onRequest 上下文写入失败，忽略：{}", e.getMessage());
        }
    }

    @Override
    public void onResponse(ChatModelResponseContext responseContext) {
        try {
            ChatResponse chatResponse = responseContext.chatResponse();
            if (chatResponse == null) {
                return;
            }
            TokenUsage usage = chatResponse.tokenUsage();
            if (usage == null) {
                return;
            }

            // 优先从 attributes 读取上下文（可跨线程），否则回退到 ThreadLocal
            Map<Object, Object> attributes = responseContext.attributes();
            String operationId = attrString(attributes, ATTR_OPERATION_ID, TokenUsageContext::getOperationId);
            Integer userId = attrInt(attributes, ATTR_USER_ID, TokenUsageContext::getUserId);
            String bizType = attrString(attributes, ATTR_BIZ_TYPE, TokenUsageContext::getBizType);
            String sessionId = attrString(attributes, ATTR_SESSION_ID, TokenUsageContext::getSessionId);
            String bizKey = attrString(attributes, ATTR_BIZ_KEY, TokenUsageContext::getBizKey);

            // 没有业务上下文（如后台内部调用）则不统计，避免脏数据
            if (operationId == null || userId == null) {
                log.debug("=== Token统计跳过：无业务上下文，model: {}", chatResponse.modelName());
                return;
            }

            String modelName = chatResponse.modelName();
            Integer inputTokens = usage.inputTokenCount();
            Integer outputTokens = usage.outputTokenCount();
            Integer totalTokens = usage.totalTokenCount();
            if (totalTokens == null) {
                totalTokens = (inputTokens == null ? 0 : inputTokens) + (outputTokens == null ? 0 : outputTokens);
            }

            aiTokenUsageService.record(userId, operationId, bizType, sessionId, bizKey, modelName,
                    inputTokens, outputTokens, totalTokens);
            // 写入操作级汇总，供流末尾哨兵 / SSE 读取本次操作总额
            TokenUsageContext.addTokens(operationId,
                    inputTokens == null ? 0 : inputTokens,
                    outputTokens == null ? 0 : outputTokens,
                    totalTokens);
            log.debug("=== Token统计成功！operationId: {}, bizType: {}, bizKey: {}, model: {}, total: {}",
                    operationId, bizType, bizKey, modelName, totalTokens);
        } catch (Exception e) {
            // 统计绝不能影响主业务
            log.warn("=== Token统计 onResponse 异常，忽略：{}", e.getMessage());
        }
    }

    @Override
    public void onError(ChatModelErrorContext errorContext) {
        // 调用失败无 token 数据，无需处理
    }

    private String attrString(Map<Object, Object> attributes, String key, java.util.function.Supplier<String> fallback) {
        if (attributes != null && attributes.get(key) instanceof String s) {
            return s;
        }
        return fallback.get();
    }

    private Integer attrInt(Map<Object, Object> attributes, String key, java.util.function.Supplier<Integer> fallback) {
        if (attributes != null && attributes.get(key) instanceof Integer i) {
            return i;
        }
        return fallback.get();
    }
}
