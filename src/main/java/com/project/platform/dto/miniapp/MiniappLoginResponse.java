package com.project.platform.dto.miniapp;

import com.project.platform.dto.CurrentUserDTO;
import lombok.Data;

import java.time.Instant;

@Data
public class MiniappLoginResponse {
    private String loginState;
    private boolean bindRequired;
    private String token;
    private CurrentUserDTO currentUser;
    private String bindTicket;
    private Instant bindTicketExpiresAt;
}
