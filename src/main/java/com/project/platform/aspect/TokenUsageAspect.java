package com.project.platform.aspect;

import com.project.platform.agents.config.utils.Tools;
import com.project.platform.agents.entry.ChatForm;
import com.project.platform.annotation.TrackAiUsage;
import com.project.platform.context.TokenUsageContext;
import com.project.platform.entity.AiTokenUsage.BizType;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * Token 统计上下文切面
 * <p>
 * 拦截所有标注 {@link TrackAiUsage} 的业务入口，在调用期间建立 Token 统计上下文，
 * 供 {@code TokenUsageListener} 在模型响应时读取，从而把 token 消耗关联到
 * 具体用户、业务场景、会话。
 * </p>
 * <p>
 * 两种调用形态分别处理：
 * <ul>
 *   <li>同步方法（如课程生成）：方法进入即开启上下文，返回后清理；</li>
 *   <li>流式方法（Flux，如对话）：模型在订阅时才真正调用，因此在 doOnSubscribe
 *       开启上下文、doFinally 清理，保证订阅链路上的模型调用能拿到上下文。</li>
 * </ul>
 * </p>
 */
@Aspect
@Component
@Slf4j
public class TokenUsageAspect {

    @Resource
    private Tools tools;

    @Around("@annotation(trackAiUsage)")
    public Object around(ProceedingJoinPoint joinPoint, TrackAiUsage trackAiUsage) throws Throwable {
        Integer userId = tools.getCurrentUserIdInteger();
        BizType bizType = resolveBizType(trackAiUsage.value().name());
        String sessionId = extractSessionId(joinPoint.getArgs());

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        boolean fluxReturn = Flux.class.isAssignableFrom(signature.getMethod().getReturnType());

        // 同步方法：进入即开启上下文
        if (!fluxReturn) {
            TokenUsageContext.begin(userId, bizType, sessionId);
        }

        try {
            Object result = joinPoint.proceed();

            // 流式方法：订阅时开启上下文，终止时清理
            if (result instanceof Flux<?> flux) {
                Integer finalUserId = userId;
                BizType finalBizType = bizType;
                String finalSessionId = sessionId;
                return flux
                        .doOnSubscribe(subscription -> TokenUsageContext.begin(finalUserId, finalBizType, finalSessionId))
                        .doFinally(signal -> TokenUsageContext.clear());
            }
            return result;
        } finally {
            if (!fluxReturn) {
                TokenUsageContext.clear();
            }
        }
    }

    /** 从方法参数中提取会话ID（ChatForm.memoryId） */
    private String extractSessionId(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof ChatForm form) {
                return form.getMemoryId();
            }
        }
        return null;
    }

    /** ToolType 名称与 BizType 枚举一致，直接映射 */
    private BizType resolveBizType(String name) {
        try {
            return BizType.valueOf(name);
        } catch (IllegalArgumentException e) {
            log.warn("=== Token统计：未知业务类型 {}，按 null 处理", name);
            return null;
        }
    }
}
