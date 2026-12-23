package com.project.platform.controller.miniapp;

import com.project.platform.dto.AvatarTicketResponse;
import com.project.platform.entity.DigitalHuman;
import com.project.platform.service.DigitalHumanService;
import com.project.platform.service.course.AvatarTicketService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.service.miniapp.MiniappRateLimiter;
import com.project.platform.vo.ResponseVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 微信小程序数字人控制器
 * <p>
 * 提供数字人列表查询和票据获取功能。
 * 数字人票据用于前端 SDK 初始化数字人渲染实例，需经过频率限制。
 */
@RestController
@RequestMapping("/miniapp/digital-human")
public class MiniappDigitalHumanController {

    /** 当前登录学生解析器 */
    private final MiniappCurrentStudentResolver currentStudentResolver;
    /** 数字人服务 */
    private final DigitalHumanService digitalHumanService;
    /** 数字人票据服务 */
    private final AvatarTicketService avatarTicketService;
    /** 频率限制器 */
    private final MiniappRateLimiter rateLimiter;

    public MiniappDigitalHumanController(MiniappCurrentStudentResolver currentStudentResolver,
                                         DigitalHumanService digitalHumanService,
                                         AvatarTicketService avatarTicketService,
                                         MiniappRateLimiter rateLimiter) {
        this.currentStudentResolver = currentStudentResolver;
        this.digitalHumanService = digitalHumanService;
        this.avatarTicketService = avatarTicketService;
        this.rateLimiter = rateLimiter;
    }

    /**
     * 获取可用数字人列表
     * <p>
     * 返回所有启用状态的数字人及其能力标识（是否支持小程序 Avatar、音频等）。
     */
    @GetMapping("/list")
    public ResponseVO<Map<String, Object>> list() {
        currentStudentResolver.currentStudentId();
        List<DigitalHuman> digitalHumans = digitalHumanService.list();
        List<Map<String, Object>> items = (digitalHumans == null ? List.<DigitalHuman>of() : digitalHumans).stream()
                .map(this::toMobileItem)
                .toList();
        return ResponseVO.ok(Map.of("list", items, "total", items.size()));
    }

    /**
     * 获取数字人票据
     * <p>
     * 为指定数字人生成一次性票据（含 appId、sceneId、签名 URL 等），
     * 前端凭此票据初始化讯飞数字人 SDK。每次调用受频率限制。
     *
     * @param digitalHumanId 数字人唯一标识
     * @param courseId       课程 ID（可选，用于上下文关联）
     * @param sectionId      小节 ID（可选）
     */
    @GetMapping("/{digitalHumanId}/ticket")
    public ResponseVO<Map<String, Object>> ticket(@PathVariable String digitalHumanId,
                                                  @RequestParam(required = false) Integer courseId,
                                                  @RequestParam(required = false) Integer sectionId) {
        Integer studentId = currentStudentResolver.currentStudentId();
        rateLimiter.check("DIGITAL_HUMAN_TICKET", String.valueOf(studentId));
        AvatarTicketResponse ticket = avatarTicketService.create(digitalHumanId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("appId", ticket.getAppId());
        result.put("sceneId", ticket.getSceneId());
        result.put("sceneVersion", ticket.getSceneVersion());
        result.put("serverUrl", ticket.getServerUrl());
        result.put("signedUrl", ticket.getSignedUrl());
        result.put("avatarId", ticket.getAvatarId());
        result.put("vcn", ticket.getVcn());
        result.put("expiresAt", ticket.getExpiresAt());
        result.put("courseId", courseId);
        result.put("sectionId", sectionId);
        result.put("capability", Map.of(
                "supportsMiniappAvatar", true,
                "supportsAudio", ticket.getVcn() != null,
                "supportsTextFallback", true,
                "ticketRequired", true));
        return ResponseVO.ok(result);
    }

    /** 将数字人实体转换为小程序端展示格式，含能力标识 */
    private Map<String, Object> toMobileItem(DigitalHuman item) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("digitalHumanId", item.getDigitalHumanId());
        result.put("name", item.getName());
        result.put("role", item.getDescription());
        result.put("cover", item.getImageUrl());
        result.put("availabilityState", item.getStatus());
        result.put("capability", Map.of(
                "supportsMiniappAvatar", item.getAvatarId() != null && !item.getAvatarId().isBlank(),
                "supportsAudio", item.getVcn() != null && !item.getVcn().isBlank(),
                "supportsTextFallback", true,
                "ticketRequired", true));
        return result;
    }
}
