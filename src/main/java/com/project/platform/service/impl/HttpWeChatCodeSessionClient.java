package com.project.platform.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.project.platform.dto.miniapp.WeChatSessionDTO;
import com.project.platform.exception.CustomException;
import com.project.platform.properties.MiniappWechatProperties;
import com.project.platform.service.miniapp.WeChatCodeSessionClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

@Service
public class HttpWeChatCodeSessionClient implements WeChatCodeSessionClient {

    private final MiniappWechatProperties properties;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public HttpWeChatCodeSessionClient(MiniappWechatProperties properties) {
        this.properties = properties;
    }

    @Override
    public WeChatSessionDTO exchange(String code) {
        if (code == null || code.isBlank()) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "微信登录 code 不能为空");
        }
        if (properties.isMockCodeExchangeEnabled() || code.startsWith("mock:")) {
            String openId = code.startsWith("mock:") ? code.substring("mock:".length()) : code;
            return new WeChatSessionDTO(openId, null, "mock-session-key");
        }
        if (isBlank(properties.getAppId()) || isBlank(properties.getAppSecret())) {
            throw new CustomException(HttpStatus.SERVICE_UNAVAILABLE, "微信小程序登录配置未完成");
        }

        try {
            URI uri = UriComponentsBuilder.fromHttpUrl(properties.getCode2SessionUrl())
                    .queryParam("appid", properties.getAppId())
                    .queryParam("secret", properties.getAppSecret())
                    .queryParam("js_code", code)
                    .queryParam("grant_type", "authorization_code")
                    .build(true)
                    .toUri();
            HttpRequest request = HttpRequest.newBuilder(uri).GET().build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            JSONObject body = JSONObject.parseObject(response.body());
            Integer errCode = body.getInteger("errcode");
            if (errCode != null && errCode != 0) {
                throw new CustomException(HttpStatus.BAD_REQUEST, "微信登录 code 无效，请重试");
            }
            String openId = body.getString("openid");
            String sessionKey = body.getString("session_key");
            if (isBlank(openId) || isBlank(sessionKey)) {
                throw new CustomException(HttpStatus.BAD_REQUEST, "微信登录响应无效，请重试");
            }
            return new WeChatSessionDTO(openId, body.getString("unionid"), sessionKey);
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            throw new CustomException(HttpStatus.BAD_GATEWAY, "微信登录服务暂不可用，请稍后重试");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
