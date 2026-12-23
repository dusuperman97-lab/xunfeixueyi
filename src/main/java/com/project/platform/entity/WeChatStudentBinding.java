package com.project.platform.entity;

import lombok.Data;

import java.time.Instant;

@Data
public class WeChatStudentBinding {
    private Long id;
    private Integer studentId;
    private String appId;
    private String openId;
    private String unionId;
    private String bindStatus;
    private Instant bindTime;
    private Instant lastLoginTime;
    private String lastLoginIp;
    private Instant createdAt;
    private Instant updatedAt;
}
