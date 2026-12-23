package com.project.platform.entity;

import lombok.Data;

import java.time.Instant;

@Data
public class MiniappBindTicket {
    private Long id;
    private String ticket;
    private String appId;
    private String openId;
    private String unionId;
    private Instant expiresAt;
    private Instant consumedAt;
    private Instant createdAt;
}
