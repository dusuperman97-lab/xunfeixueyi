package com.project.platform.controller.miniapp;

import com.project.platform.dto.CurrentUserDTO;
import com.project.platform.dto.miniapp.MiniappBindStudentRequest;
import com.project.platform.dto.miniapp.MiniappLoginResponse;
import com.project.platform.dto.miniapp.MiniappWechatLoginRequest;
import com.project.platform.mapper.WeChatStudentBindingMapper;
import com.project.platform.service.miniapp.MiniappAuthService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ResponseVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 微信小程序认证控制器
 * <p>
 * 提供小程序端的身份认证功能，包括：
 * <ul>
 *   <li>微信一键登录</li>
 *   <li>学生账号绑定</li>
 *   <li>登出</li>
 *   <li>会话状态查询</li>
 * </ul>
 */
@RestController
@RequestMapping("/miniapp/auth")
public class MiniappAuthController {

    /** 小程序认证服务 */
    private final MiniappAuthService miniappAuthService;
    /** 当前登录学生解析器 */
    private final MiniappCurrentStudentResolver currentStudentResolver;
    /** 微信学生绑定 Mapper */
    private final WeChatStudentBindingMapper bindingMapper;

    public MiniappAuthController(MiniappAuthService miniappAuthService,
                                 MiniappCurrentStudentResolver currentStudentResolver,
                                 WeChatStudentBindingMapper bindingMapper) {
        this.miniappAuthService = miniappAuthService;
        this.currentStudentResolver = currentStudentResolver;
        this.bindingMapper = bindingMapper;
    }

    /**
     * 微信小程序登录
     * <p>
     * 通过微信 code 换取 openId，完成登录并返回 token 及学生绑定状态。
     *
     * @param request        登录请求（含微信 code）
     * @param servletRequest HTTP 请求对象，用于获取客户端 IP
     * @return 登录响应（含 token、bindStatus 等）
     */
    @PostMapping("/wechat-login")
    public ResponseVO<MiniappLoginResponse> wechatLogin(@RequestBody MiniappWechatLoginRequest request,
                                                        HttpServletRequest servletRequest) {
        return ResponseVO.ok(miniappAuthService.wechatLogin(request, clientIp(servletRequest)));
    }

    /**
     * 绑定学生账号
     * <p>
     * 将已登录的微信 openId 与指定学生账号绑定。
     *
     * @param request        绑定请求（含学生用户名/密码）
     * @param servletRequest HTTP 请求对象
     * @return 绑定后的登录响应
     */
    @PostMapping("/bind-student")
    public ResponseVO<MiniappLoginResponse> bindStudent(@RequestBody MiniappBindStudentRequest request,
                                                        HttpServletRequest servletRequest) {
        return ResponseVO.ok(miniappAuthService.bindStudent(request, clientIp(servletRequest)));
    }

    /**
     * 登出
     * <p>
     * 前端清除本地 token，后端暂无需额外处理。
     */
    @PostMapping("/logout")
    public ResponseVO<Void> logout() {
        return ResponseVO.ok(null);
    }

    /**
     * 查询当前会话状态
     * <p>
     * 返回登录状态、微信绑定状态及当前用户信息。
     */
    @GetMapping("/session")
    public ResponseVO<Map<String, Object>> session() {
        Integer studentId = currentStudentResolver.currentStudentId();
        CurrentUserDTO user = currentStudentResolver.currentUser();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("loginState", "BOUND");
        result.put("bindStatus", bindingMapper.selectActiveByAppIdAndStudentId(null, studentId) == null ? "UNBOUND" : "BOUND");
        result.put("currentUser", user);
        return ResponseVO.ok(result);
    }

    /**
     * 获取客户端真实 IP
     * <p>
     * 优先从 X-Forwarded-For 头取代理转发的 IP，
     * 若无代理则直接从 request.getRemoteAddr() 获取。
     */
    private String clientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
