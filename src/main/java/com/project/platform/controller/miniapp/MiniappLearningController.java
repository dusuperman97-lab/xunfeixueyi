package com.project.platform.controller.miniapp;

import com.project.platform.entity.LearningActionEvent;
import com.project.platform.entity.StudentSectionProgress;
import com.project.platform.service.LearningWorkspaceService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ResponseVO;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 微信小程序学习行为控制器
 * <p>
 * 负责接收并记录小程序端上报的学习行为事件，
 * 如内容查看、练习完成、小节完成等。
 */
@RestController
@RequestMapping("/miniapp/learning")
public class MiniappLearningController {

    /** 当前登录学生解析器 */
    private final MiniappCurrentStudentResolver currentStudentResolver;
    /** 学习工作区服务 */
    private final LearningWorkspaceService learningWorkspaceService;

    public MiniappLearningController(MiniappCurrentStudentResolver currentStudentResolver,
                                     LearningWorkspaceService learningWorkspaceService) {
        this.currentStudentResolver = currentStudentResolver;
        this.learningWorkspaceService = learningWorkspaceService;
    }

    /**
     * 记录学习行为事件
     * <p>
     * 自动填充当前学生 ID 和来源信息（clientSource/triggerSource），
     * 用于后续画像分析和学习路径推荐。
     *
     * @param event 学习行为事件（前端传入基础信息，后端补全身份和来源）
     * @return 更新后的小节进度
     */
    @PostMapping("/events")
    public ResponseVO<StudentSectionProgress> recordEvent(@RequestBody LearningActionEvent event) {
        // 自动注入当前学生ID
        event.setStudentId(currentStudentResolver.currentStudentId());
        // 默认来源为微信小程序
        if (event.getClientSource() == null || event.getClientSource().isBlank()) {
            event.setClientSource("WECHAT_MINIPROGRAM");
        }
        if (event.getTriggerSource() == null || event.getTriggerSource().isBlank()) {
            event.setTriggerSource("MINIAPP");
        }
        return ResponseVO.ok(learningWorkspaceService.recordEvent(event));
    }
}
