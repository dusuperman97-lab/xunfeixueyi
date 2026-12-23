package com.project.platform.service.miniapp;

import com.project.platform.dto.miniapp.WeChatSessionDTO;

public interface WeChatCodeSessionClient {
    WeChatSessionDTO exchange(String code);
}
