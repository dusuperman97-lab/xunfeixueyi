package com.project.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChatMessageDTO {
    private String type;
    private List<String> docUrls;
    private List<String> imagUrls;
    private String content;
    private Long timestamp;
    /** 本次回答消耗的 token 统计（assistant 消息有值），格式 {"input":..,"output":..,"total":..} */
    private String tokenStats;

    public ChatMessageDTO(String type, List<String> docUrls, List<String> imagUrls,
                          String content, Long timestamp) {
        this(type, docUrls, imagUrls, content, timestamp, null);
    }
}
