package com.project.platform.controller.stats;

import com.project.platform.agents.config.utils.Tools;
import com.project.platform.service.AiTokenUsageService;
import com.project.platform.vo.ResponseVO;
import com.project.platform.vo.TokenUsageRowVO;
import com.project.platform.vo.TokenUsageSummaryVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Token 消耗统计控制器
 * <p>
 * 所有接口只统计当前登录用户自己的数据。
 * </p>
 */
@RestController
@RequestMapping("/xunfei/token-usage")
@Slf4j
public class TokenUsageController {

    @Resource
    private AiTokenUsageService aiTokenUsageService;

    @Resource
    private Tools tools;

    /** 一次性返回看板所需全部数据（总览 + 场景 + 会话 + 趋势 + 模型 + 操作明细） */
    @GetMapping("/dashboard")
    public ResponseVO<Map<String, Object>> dashboard() {
        Integer userId = tools.getCurrentUserIdInteger();
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("summary", aiTokenUsageService.getSummary(userId));
            data.put("byBizType", aiTokenUsageService.getByBizType(userId));
            data.put("bySession", aiTokenUsageService.getBySession(userId));
            data.put("byDay", aiTokenUsageService.getByDay(userId, 7));
            data.put("byModel", aiTokenUsageService.getByModel(userId));
            data.put("operations", aiTokenUsageService.getOperations(userId, null, 30));
            return ResponseVO.ok(data);
        } catch (Exception e) {
            log.error("=== 获取Token统计看板数据失败，userId: {}", userId, e);
            return ResponseVO.error("获取失败：" + e.getMessage());
        }
    }

    /** 总览 */
    @GetMapping("/summary")
    public ResponseVO<TokenUsageSummaryVO> summary() {
        Integer userId = tools.getCurrentUserIdInteger();
        return ResponseVO.ok(aiTokenUsageService.getSummary(userId));
    }

    /** 按业务场景聚合 */
    @GetMapping("/by-biz-type")
    public ResponseVO<List<TokenUsageRowVO>> byBizType() {
        Integer userId = tools.getCurrentUserIdInteger();
        return ResponseVO.ok(aiTokenUsageService.getByBizType(userId));
    }

    /** 按会话聚合 */
    @GetMapping("/by-session")
    public ResponseVO<List<TokenUsageRowVO>> bySession() {
        Integer userId = tools.getCurrentUserIdInteger();
        return ResponseVO.ok(aiTokenUsageService.getBySession(userId));
    }

    /** 按日期趋势 */
    @GetMapping("/by-day")
    public ResponseVO<List<TokenUsageRowVO>> byDay(@RequestParam(defaultValue = "7") int days) {
        Integer userId = tools.getCurrentUserIdInteger();
        return ResponseVO.ok(aiTokenUsageService.getByDay(userId, days));
    }

    /** 按模型聚合 */
    @GetMapping("/by-model")
    public ResponseVO<List<TokenUsageRowVO>> byModel() {
        Integer userId = tools.getCurrentUserIdInteger();
        return ResponseVO.ok(aiTokenUsageService.getByModel(userId));
    }

    /**
     * 单次业务操作明细：一次对话/一节课消耗多少 token
     *
     * @param bizType 可选，业务类型筛选
     * @param limit   可选，返回条数，默认 50
     */
    @GetMapping("/operations")
    public ResponseVO<List<TokenUsageRowVO>> operations(
            @RequestParam(required = false) String bizType,
            @RequestParam(defaultValue = "50") int limit) {
        Integer userId = tools.getCurrentUserIdInteger();
        return ResponseVO.ok(aiTokenUsageService.getOperations(userId, bizType, limit));
    }

    /** 查询某个小节的 token 消耗（sectionId 作为 bizKey） */
    @GetMapping("/by-biz-key")
    public ResponseVO<TokenUsageRowVO> byBizKey(@RequestParam String bizKey) {
        Integer userId = tools.getCurrentUserIdInteger();
        return ResponseVO.ok(aiTokenUsageService.getByBizKey(userId, bizKey));
    }
}
