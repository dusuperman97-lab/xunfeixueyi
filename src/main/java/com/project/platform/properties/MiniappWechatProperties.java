package com.project.platform.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "miniapp.wechat")
public class MiniappWechatProperties {
    private String appId;
    private String appSecret;
    private String code2SessionUrl = "https://api.weixin.qq.com/sns/jscode2session";
    private int bindTicketTtlSeconds = 300;
    private boolean mockCodeExchangeEnabled = false;
}
