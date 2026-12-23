package com.project.platform.service.miniapp;

import com.project.platform.dto.miniapp.MiniappBindStudentRequest;
import com.project.platform.dto.miniapp.MiniappLoginResponse;
import com.project.platform.dto.miniapp.MiniappWechatLoginRequest;

public interface MiniappAuthService {
    MiniappLoginResponse wechatLogin(MiniappWechatLoginRequest request, String clientIp);

    MiniappLoginResponse bindStudent(MiniappBindStudentRequest request, String clientIp);
}
