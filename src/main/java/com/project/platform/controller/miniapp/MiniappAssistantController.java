package com.project.platform.controller.miniapp;

import com.project.platform.agents.ai.AiCodeHelperService;
import com.project.platform.dto.miniapp.MiniappAssistantChatRequest;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.service.miniapp.MiniappRateLimiter;
import com.project.platform.vo.ResponseVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/miniapp/assistant")
public class MiniappAssistantController {

    private final MiniappCurrentStudentResolver currentStudentResolver;
    private final AiCodeHelperService aiCodeHelperService;
    private final MiniappRateLimiter rateLimiter;

    public MiniappAssistantController(MiniappCurrentStudentResolver currentStudentResolver,
                                      AiCodeHelperService aiCodeHelperService,
                                      MiniappRateLimiter rateLimiter) {
        this.currentStudentResolver = currentStudentResolver;
        this.aiCodeHelperService = aiCodeHelperService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/chat")
    public ResponseVO<Map<String, Object>> chat(@RequestBody MiniappAssistantChatRequest request) {
        request = request == null ? new MiniappAssistantChatRequest() : request;
        Integer studentId = currentStudentResolver.currentStudentId();
        rateLimiter.check("AI_ASSISTANT", String.valueOf(studentId));
        String memoryId = resolveMemoryId(studentId, request.getMemoryId());
        String prompt = buildPrompt(request);
        List<String> chunks = aiCodeHelperService.streamingChat(memoryId, prompt)
                .collectList()
                .block(Duration.ofSeconds(90));
        String answer = String.join("", chunks == null ? List.of() : chunks);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("memoryId", memoryId);
        result.put("conversationId", memoryId);
        result.put("answer", answer);
        if (request.isStream()) {
            result.put("chunks", List.of(Map.of("delta", answer, "conversationId", memoryId)));
        }
        return ResponseVO.ok(result);
    }

    private String resolveMemoryId(Integer studentId, String supplied) {
        if (supplied != null && !supplied.isBlank()) {
            return supplied;
        }
        return studentId + "_miniapp_" + UUID.randomUUID().toString().substring(0, 8);
    }

    private String buildPrompt(MiniappAssistantChatRequest request) {
        StringBuilder prompt = new StringBuilder();
        prompt.append(request.getMessage() == null ? "" : request.getMessage());
        prompt.append("\n\n[miniapp-context]");
        prompt.append("\ncourseId=").append(request.getCourseId());
        prompt.append("\nchapterId=").append(request.getChapterId());
        prompt.append("\nsectionId=").append(request.getSectionId());
        if (request.getDigitalHumanId() != null && !request.getDigitalHumanId().isBlank()) {
            prompt.append("\ndigitalHumanId=").append(request.getDigitalHumanId());
        }
        prompt.append("\nactiveModule=").append(request.getActiveModule());
        prompt.append("\nactiveKnowledgePoint=").append(request.getActiveKnowledgePoint());
        prompt.append("\ntriggerSource=").append(request.getTriggerSource());
        prompt.append("\nclientSource=WECHAT_MINIPROGRAM");
        return prompt.toString();
    }
}
