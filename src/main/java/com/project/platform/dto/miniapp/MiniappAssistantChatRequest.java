package com.project.platform.dto.miniapp;

import lombok.Data;

@Data
public class MiniappAssistantChatRequest {
    private String message;
    private String memoryId;
    private Integer courseId;
    private Integer chapterId;
    private Integer sectionId;
    private String digitalHumanId;
    private String activeModule;
    private String activeKnowledgePoint;
    private String triggerSource;
    private String clientSource;
    private boolean stream;
}
