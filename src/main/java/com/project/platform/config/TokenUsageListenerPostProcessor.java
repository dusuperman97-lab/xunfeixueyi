package com.project.platform.config;

import com.project.platform.listener.TokenUsageListener;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Token 监听器挂载处理器
 * <p>
 * LangChain4j 的 Qwen starter 不会自动收集 ChatModelListener Bean，
 * 这里在 Bean 初始化后，通过反射把 {@link TokenUsageListener} 追加到所有
 * ChatModel / StreamingChatModel 实例的 listeners 字段，确保无论当前激活
 * DeepSeek 还是 Qwen、无论同步还是流式调用，都能被统计到。
 * </p>
 */
@Slf4j
@Component
public class TokenUsageListenerPostProcessor implements BeanPostProcessor {

    @Resource
    private TokenUsageListener tokenUsageListener;

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) throws BeansException {
        if (bean instanceof ChatModel || bean instanceof StreamingChatModel) {
            attachListener(bean, beanName);
        }
        return bean;
    }

    @SuppressWarnings("unchecked")
    private void attachListener(Object bean, String beanName) {
        Field listenersField = findListenersField(bean.getClass());
        if (listenersField == null) {
            log.warn("=== Token统计：模型 Bean [{}] 未找到 listeners 字段，跳过挂载", beanName);
            return;
        }
        try {
            listenersField.setAccessible(true);
            Object existing = listenersField.get(bean);
            List<ChatModelListener> newList = new ArrayList<>();
            if (existing instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof ChatModelListener l) {
                        newList.add(l);
                    }
                }
            }
            // 避免重复挂载（DeepSeek starter 可能已自动挂过）
            boolean alreadyPresent = newList.stream().anyMatch(l -> l == tokenUsageListener);
            if (!alreadyPresent) {
                newList.add(tokenUsageListener);
                listenersField.set(bean, newList);
            }
            log.info("=== Token统计：已挂载监听器到模型 Bean [{}]，监听器数量: {}", beanName, newList.size());
        } catch (Exception e) {
            log.warn("=== Token统计：挂载监听器到模型 Bean [{}] 失败：{}", beanName, e.getMessage());
        }
    }

    /** 沿继承链查找 List&lt;ChatModelListener&gt; 类型的 listeners 字段 */
    private Field findListenersField(Class<?> clazz) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (field.getName().equalsIgnoreCase("listeners") && List.class.isAssignableFrom(field.getType())) {
                    return field;
                }
            }
            current = current.getSuperclass();
        }
        return null;
    }
}
