package com.project.platform.dto.miniapp;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MiniappBindStudentRequest {
    private String bindTicket;
    private String username;
    private String password;
}
