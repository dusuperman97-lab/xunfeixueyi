package com.project.platform.controller.resource;

import com.project.platform.agents.ai.ResourceSearchService;
import com.project.platform.agents.config.utils.Tools;
import com.project.platform.agents.entry.ChatForm;
import com.project.platform.annotation.TrackAiUsage;
import com.project.platform.entity.AiToolUsage;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

/**
 * 资源搜索控制器
 * 处理学习资源的搜索和推荐
 */
@RestController
@RequestMapping("/xunfei/resource")
@Slf4j
public class ResourceSearchController {

    @Resource
    private ResourceSearchService resourceSearchService;

    @Resource
    private Tools tools;

    /**
     * 资源搜索模式 - 流式接口
     * 根据用户需求搜索并推送多模态学习资源(图片、视频、文章等)
     */
    @PostMapping(value = "/search")
    @TrackAiUsage(AiToolUsage.ToolType.RESOURCE)
    public Flux<String> resourceSearch(@RequestBody ChatForm chatForm, HttpServletResponse response) {
        String memoryId = chatForm.getMemoryId();
        Integer userId = tools.getCurrentUserIdInteger();

        // 校验用户消息不能为空
        if (chatForm.getMessage() == null || chatForm.getMessage().trim().isEmpty()) {
            log.error("=== 资源搜索失败：用户消息为空！userId: {}", userId);
            return Flux.error(new IllegalArgumentException("搜索关键词不能为空，请输入您想查找的学习资源主题"));
        }

        // 如果没有传入 memoryId,生成新的会话ID
        if (memoryId == null || memoryId.isEmpty()) {
//            memoryId = userId + "_resource_" + java.util.UUID.randomUUID().toString().substring(0, 8);
            memoryId = userId + "_resource_" + java.util.UUID.randomUUID().toString().substring(0, 8);
            log.info("=== 生成新资源搜索会话ID: {}", memoryId);
        } else {
            log.info("=== 使用已有资源搜索会话ID: {}", memoryId);
        }

        response.setHeader("X-Conversation-Id", memoryId);
        response.setHeader("Content-Type", "text/plain; charset=UTF-8");
        response.setHeader("Cache-Control", "no-cache");

        log.info("=== 资源搜索被调用!userId: {}, memoryId: {}, 搜索关键词:{}", userId, memoryId, chatForm.getMessage());

        // 调用资源搜索服务（非流式），添加异常处理
        try {
            String chatResult = resourceSearchService.chat(memoryId, chatForm.getMessage());
            return Flux.just(chatResult);
        } catch (Exception error) {
            log.error("=== 资源搜索发生错误！error: {}", error.getMessage(), error);
            String errorMsg = "抱歉，资源搜索暂时遇到问题，请稍后重试。";
            if (error.getMessage() != null && error.getMessage().contains("Connection reset")) {
                errorMsg = "网络连接超时，请检查网络后重试或尝试简化搜索关键词。";
            } else if (error.getMessage() != null && error.getMessage().contains("UNAVAILABLE")) {
                errorMsg = "AI服务暂时不可用，请稍后重试。";
            } else if (error.getMessage() != null && error.getMessage().contains("messages and prompt must not all null")) {
                errorMsg = "会话初始化失败，请刷新页面后重试。";
            }
            return Flux.just(errorMsg);
        }
    }
}
