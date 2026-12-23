package com.project.platform.controller.miniapp;

import com.project.platform.dto.CourseCompletionDTO;
import com.project.platform.dto.CurrentUserDTO;
import com.project.platform.entity.QuestionTestRecord;
import com.project.platform.entity.StudentProfile;
import com.project.platform.mapper.WeChatStudentBindingMapper;
import com.project.platform.service.CourseService;
import com.project.platform.service.QuestionTestRecordService;
import com.project.platform.service.StudentProfileService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ResponseVO;
import com.project.platform.vo.StudentProfileDashboardVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 微信小程序学生画像控制器
 * <p>
 * 提供学生个人画像的查询功能，包括：
 * <ul>
 *   <li>用户基本信息与微信绑定状态</li>
 *   <li>学习画像（优势、薄弱点、学习风格等）</li>
 *   <li>学习统计数据（学习时长、完成小节数、错题数等）</li>
 *   <li>Dashboard 综合面板数据</li>
 * </ul>
 */
@RestController
@RequestMapping("/miniapp/profile")
public class MiniappProfileController {

    /** 当前登录学生解析器 */
    private final MiniappCurrentStudentResolver currentStudentResolver;
    /** 学生画像服务 */
    private final StudentProfileService studentProfileService;
    /** 微信学生绑定 Mapper */
    private final WeChatStudentBindingMapper bindingMapper;
    /** 课程服务 */
    private final CourseService courseService;
    /** 题库测试记录服务 */
    private final QuestionTestRecordService testRecordService;

    public MiniappProfileController(MiniappCurrentStudentResolver currentStudentResolver,
                                    StudentProfileService studentProfileService,
                                    WeChatStudentBindingMapper bindingMapper,
                                    CourseService courseService,
                                    QuestionTestRecordService testRecordService) {
        this.currentStudentResolver = currentStudentResolver;
        this.studentProfileService = studentProfileService;
        this.bindingMapper = bindingMapper;
        this.courseService = courseService;
        this.testRecordService = testRecordService;
    }

    /**
     * 画像聚合数据
     * <p>
     * 一次性返回学生画像相关的全部数据：用户信息、画像详情、
     * Dashboard、学习统计、微信绑定状态等。
     */
    @GetMapping("/summary")
    public ResponseVO<Map<String, Object>> summary() {
        Integer studentId = currentStudentResolver.currentStudentId();
        CurrentUserDTO user = currentStudentResolver.currentUser();
        StudentProfile profile = studentProfileService.getProfileByStudentId(studentId);
        StudentProfileDashboardVO dashboard = studentProfileService.getDashboard(studentId);
        String bindingStatus = bindingMapper.selectActiveByAppIdAndStudentId(null, studentId) == null ? "UNBOUND" : "BOUND";
        String profileStatus = profile == null ? "MISSING" : "READY";

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("currentUser", currentUserMap(user, profile, bindingStatus, profileStatus));
        result.put("profile", mobileProfile(profile));
        result.put("rawProfile", profile);
        result.put("dashboard", dashboard);
        result.put("statistics", statistics(studentId, profile, dashboard));
        result.put("bindingStatus", bindingStatus);
        result.put("bindStatus", bindingStatus);
        result.put("profileStatus", profileStatus);
        return ResponseVO.ok(result);
    }

    /** 构建小程序端用户信息 Map，优先使用昵称作为展示名称 */
    private Map<String, Object> currentUserMap(CurrentUserDTO user,
                                               StudentProfile profile,
                                               String bindingStatus,
                                               String profileStatus) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (user != null) {
            result.put("id", user.getId());
            result.put("type", user.getType());
            result.put("username", user.getUsername());
            result.put("nickname", user.getNickname());
            result.put("avatarUrl", user.getAvatarUrl());
            result.put("tel", user.getTel());
            result.put("email", user.getEmail());
        }
        result.put("name", defaultString(user == null ? null : user.getNickname(),
                profile == null ? null : profile.getNickname(),
                user == null ? null : user.getUsername(),
                profile == null ? null : profile.getUsername(),
                "学生"));
        result.put("grade", profile == null ? "" : defaultString(profile.getGrade(), ""));
        result.put("studentNo", defaultString(user == null ? null : user.getUsername(), profile == null ? null : profile.getUsername(), String.valueOf(user == null ? "" : user.getId())));
        result.put("bindStatus", bindingStatus);
        result.put("profileStatus", profileStatus);
        return result;
    }

    /** 汇总学习统计指标：学习时长、完成小节数、错题数、掌握知识点数 */
    private Map<String, Object> statistics(Integer studentId, StudentProfile profile, StudentProfileDashboardVO dashboard) {
        List<CourseCompletionDTO> courses = courseService.getUserCoursesCompletion(studentId);
        courses = courses == null ? List.of() : courses;
        int completedSections = courses.stream()
                .map(CourseCompletionDTO::getCompletedSections)
                .filter(value -> value != null)
                .mapToInt(Integer::intValue)
                .sum();
        List<QuestionTestRecord> wrongQuestions = testRecordService.getWrongQuestions(studentId, null);
        wrongQuestions = wrongQuestions == null ? List.of() : wrongQuestions;

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("learnedMinutes", learnedMinutes(profile, dashboard));
        result.put("completedSections", completedSections);
        result.put("wrongQuestions", wrongQuestions.size());
        result.put("masteredKnowledgePoints", masteredKnowledgePoints(profile, dashboard));
        return result;
    }

    /** 将画像实体转换为小程序端展示格式 */
    private Map<String, Object> mobileProfile(StudentProfile profile) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (profile == null) {
            result.put("suggestion", "暂无画像建议");
            result.put("strengths", List.of());
            result.put("weaknesses", List.of());
            result.put("status", "MISSING");
            return result;
        }
        result.put("id", profile.getId());
        result.put("status", "READY");
        result.put("suggestion", defaultString(profile.getCognitiveStyleSummary(), profile.getLearningGoal(), profile.getInterestSummary(), "继续保持稳定学习节奏。"));
        result.put("strengths", strengths(profile));
        result.put("weaknesses", weaknesses(profile));
        result.put("major", profile.getMajor());
        result.put("grade", profile.getGrade());
        result.put("learningGoal", profile.getLearningGoal());
        result.put("learningStyle", profile.getLearningStyle());
        return result;
    }

    /** 提取画像中的优势标签（各项评分 ≥ 80 分即为优势） */
    private List<String> strengths(StudentProfile profile) {
        List<String> result = new ArrayList<>();
        addIfScoreAtLeast(result, "概念清晰", profile.getConceptClarity(), 80);
        addIfScoreAtLeast(result, "记忆稳固", profile.getMemoryStability(), 80);
        addIfScoreAtLeast(result, "迁移能力强", profile.getTransferAbility(), 80);
        addIfScoreAtLeast(result, "结构完整", profile.getStructuralIntegrity(), 80);
        addIfScoreAtLeast(result, "知识深度好", profile.getKnowledgeDepth(), 80);
        if (result.isEmpty() && profile.getLearningStyle() != null && !profile.getLearningStyle().isBlank()) {
            result.add(profile.getLearningStyle());
        }
        return result;
    }

    /** 提取画像中的薄弱点标签（各项评分 < 60 分 + 解析 WeaknessPoints 字段） */
    private List<String> weaknesses(StudentProfile profile) {
        List<String> result = new ArrayList<>();
        addIfScoreBelow(result, "概念清晰度待提升", profile.getConceptClarity(), 60);
        addIfScoreBelow(result, "记忆稳固性待提升", profile.getMemoryStability(), 60);
        addIfScoreBelow(result, "迁移能力待提升", profile.getTransferAbility(), 60);
        addIfScoreBelow(result, "结构完整性待提升", profile.getStructuralIntegrity(), 60);
        addIfScoreBelow(result, "知识深度待提升", profile.getKnowledgeDepth(), 60);
        result.addAll(parseWeaknessPoints(profile.getWeaknessPoints()));
        return result.stream().distinct().toList();
    }

    /** 解析 WeaknessPoints 字段（支持逗号、分号、顿号、换行等多种分隔符） */
    private List<String> parseWeaknessPoints(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        String cleaned = value.replace("[", "")
                .replace("]", "")
                .replace("\"", "")
                .replace("'", "");
        List<String> result = new ArrayList<>();
        for (String item : cleaned.split("[,，;；、\\n]")) {
            String trimmed = item.trim();
            if (!trimmed.isBlank()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    /** 获取学习时长（优先取画像数据，其次取 Dashboard 数据） */
    private int learnedMinutes(StudentProfile profile, StudentProfileDashboardVO dashboard) {
        if (profile != null && profile.getAvgDailyStudyMinutes() != null) {
            return profile.getAvgDailyStudyMinutes().intValue();
        }
        StudentProfileDashboardVO.StatsOverview overview = dashboard == null ? null : dashboard.getStatsOverview();
        return overview == null || overview.getStudyMinutes() == null ? 0 : overview.getStudyMinutes();
    }

    /**
     * 获取掌握知识点数
     * <p>
     * 优先取 Dashboard 的 knowledgeMastery，
     * 否则取画像五项评分的平均值作为估算。
     */
    private int masteredKnowledgePoints(StudentProfile profile, StudentProfileDashboardVO dashboard) {
        StudentProfileDashboardVO.StatsOverview overview = dashboard == null ? null : dashboard.getStatsOverview();
        if (overview != null && overview.getKnowledgeMastery() != null) {
            return overview.getKnowledgeMastery();
        }
        if (profile == null) {
            return 0;
        }
        int sum = 0;
        int count = 0;
        Integer[] scores = {profile.getConceptClarity(), profile.getMemoryStability(), profile.getTransferAbility(), profile.getStructuralIntegrity(), profile.getKnowledgeDepth()};
        for (Integer score : scores) {
            if (score != null) {
                sum += score;
                count++;
            }
        }
        return count == 0 ? 0 : sum / count;
    }

    private void addIfScoreAtLeast(List<String> result, String label, Integer score, int threshold) {
        if (score != null && score >= threshold) {
            result.add(label);
        }
    }

    private void addIfScoreBelow(List<String> result, String label, Integer score, int threshold) {
        if (score != null && score < threshold) {
            result.add(label);
        }
    }

    private String defaultString(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }
}
