package com.project.platform.agents.config.model;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 全局大模型切换配置。
 *
 * <p>业务层统一引用 {@code activeChatModel} / {@code activeStreamingChatModel} 两个逻辑 Bean，
 * 由配置 {@code ai.model.provider} 决定底层实际使用哪家模型，避免在每个 {@code @AiService}
 * 或注入点硬编码具体厂商的 Bean 名。</p>
 *
 * <ul>
 *   <li>{@code provider=deepseek}（默认）：使用 OpenAI 兼容接口接入 DeepSeek</li>
 *   <li>{@code provider=qwen}：使用阿里云百炼 DashScope 的 qwen-plus</li>
 * </ul>
 *
 * <p>注意：DeepSeek 不提供 embedding 接口，RAG 的 embedding-model 始终使用 DashScope
 * 的 text-embedding-v3，不受本开关影响。</p>
 */
@Slf4j
@Configuration
public class ModelSwitchConfig {

    /** 支持 qwen 与 deepseek，未知值按 deepseek 处理并告警 */
    private static final String PROVIDER_QWEN = "qwen";
    private static final String PROVIDER_DEEPSEEK = "deepseek";

    @Value("${ai.model.provider:deepseek}")
    private String provider;

    @Resource
    private ChatModel qwenChatModel;

    @Resource
    private StreamingChatModel qwenStreamingChatModel;

    @Resource
    private ChatModel openAiChatModel;

    @Resource
    private StreamingChatModel openAiStreamingChatModel;

    /**
     * 判断是否使用 DeepSeek。未知 provider 值回退到 DeepSeek 并记录告警。
     */
    private boolean useDeepSeek() {
        if (PROVIDER_QWEN.equalsIgnoreCase(provider)) {
            return false;
        }
        if (!PROVIDER_DEEPSEEK.equalsIgnoreCase(provider)) {
            log.warn("未知的 ai.model.provider 配置值: {}，将回退使用 deepseek", provider);
        }
        return true;
    }

    /**
     * 业务层统一使用的同步 ChatModel Bean。
     */
    @Bean("activeChatModel")
    public ChatModel activeChatModel() {
        boolean deepSeek = useDeepSeek();
        log.info("=== 激活 ChatModel: {} ===", deepSeek ? "DeepSeek(open-ai)" : "qwen(dashscope)");
        return deepSeek ? openAiChatModel : qwenChatModel;
    }

    /**
     * 业务层统一使用的流式 StreamingChatModel Bean。
     */
    @Bean("activeStreamingChatModel")
    public StreamingChatModel activeStreamingChatModel() {
        boolean deepSeek = useDeepSeek();
        log.info("=== 激活 StreamingChatModel: {} ===", deepSeek ? "DeepSeek(open-ai)" : "qwen(dashscope)");
        return deepSeek ? openAiStreamingChatModel : qwenStreamingChatModel;
    }
}
