package com.project.platform.dto.miniapp;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WeChatSessionDTO {
    private String openId;
    private String unionId;
    private String sessionKey;
}
