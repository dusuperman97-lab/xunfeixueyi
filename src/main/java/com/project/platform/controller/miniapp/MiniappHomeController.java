package com.project.platform.controller.miniapp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.platform.dto.CourseCompletionDTO;
import com.project.platform.dto.CurrentUserDTO;
import com.project.platform.dto.LearningPathDTO;
import com.project.platform.entity.LearningPath;
import com.project.platform.entity.QuestionTestRecord;
import com.project.platform.service.CourseService;
import com.project.platform.service.LearningPathService;
import com.project.platform.service.QuestionTestRecordService;
import com.project.platform.service.StudentProfileService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ResponseVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 微信小程序首页控制器
 * <p>
 * 提供小程序首页聚合数据，包括：
 * <ul>
 *   <li>用户信息与画像状态</li>
 *   <li>课程进度概览</li>
 *   <li>错题与薄弱点统计</li>
 *   <li>学习路径最新任务</li>
 *   <li>推荐下一步动作</li>
 * </ul>
 * 各模块采用独立 try-catch，单个模块异常不影响其他模块数据返回。
 */
@RestController
@RequestMapping("/miniapp/home")
public class MiniappHomeController {

    /** 当前登录学生解析器 */
    private final MiniappCurrentStudentResolver currentStudentResolver;
    /** 课程服务 */
    private final CourseService courseService;
    /** 题库测试记录服务 */
    private final QuestionTestRecordService testRecordService;
    /** 学生画像服务 */
    private final StudentProfileService studentProfileService;
    /** 学习路径服务 */
    private final LearningPathService learningPathService;
    /** JSON 序列化工具 */
    private final ObjectMapper objectMapper = new ObjectMapper();

    public MiniappHomeController(MiniappCurrentStudentResolver currentStudentResolver,
                                 CourseService courseService,
                                 QuestionTestRecordService testRecordService,
                                 StudentProfileService studentProfileService,
                                 LearningPathService learningPathService) {
        this.currentStudentResolver = currentStudentResolver;
        this.courseService = courseService;
        this.testRecordService = testRecordService;
        this.studentProfileService = studentProfileService;
        this.learningPathService = learningPathService;
    }

    /**
     * 首页聚合数据
     * <p>
     * 一次性返回首页所需的全部数据，各数据模块独立加载，
     * 单个模块失败时记录到 partialFailures 中并返回默认值。
     */
    @GetMapping("/summary")
    public ResponseVO<Map<String, Object>> summary() {
        Integer studentId = currentStudentResolver.currentStudentId();
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, String>> partialFailures = new ArrayList<>();
        List<CourseCompletionDTO> courses = List.of();
        String profileStatus = "MISSING";

        try {
            profileStatus = studentProfileService.getProfileByStudentId(studentId) == null ? "MISSING" : "READY";
        } catch (Exception e) {
            partialFailures.add(Map.of("module", "profile", "message", "画像状态暂不可用"));
        }
        result.put("profileStatus", profileStatus);
        result.put("currentUser", currentUserMap(currentStudentResolver.currentUser(), profileStatus));

        try {
            courses = courseService.getUserCoursesCompletion(studentId);
            courses = courses == null ? List.of() : courses;
            result.put("recentCourses", courses);
            result.put("currentCourse", courses.isEmpty() ? null : courses.get(0));
            result.put("courseProgress", courses.isEmpty() ? 0 : courses.get(0).getCompletionRate());
        } catch (Exception e) {
            courses = List.of();
            result.put("recentCourses", courses);
            result.put("currentCourse", null);
            result.put("courseProgress", 0);
            partialFailures.add(Map.of("module", "courses", "message", "课程概览暂不可用"));
        }

        try {
            List<QuestionTestRecord> wrongQuestions = testRecordService.getWrongQuestions(studentId, null);
            List<?> practiceRecords = testRecordService.getPracticeRecords(studentId);
            wrongQuestions = wrongQuestions == null ? List.of() : wrongQuestions;
            result.put("latestWrongQuestionCount", wrongQuestions.size());
            result.put("wrongQuestionCount", wrongQuestions.size());
            result.put("weakPointCount", weakPointCount(wrongQuestions));
            result.put("recentPracticeCount", practiceRecords == null ? 0 : practiceRecords.size());
        } catch (Exception e) {
            result.put("latestWrongQuestionCount", 0);
            result.put("wrongQuestionCount", 0);
            result.put("weakPointCount", 0);
            result.put("recentPracticeCount", 0);
            partialFailures.add(Map.of("module", "questionBank", "message", "题库概览暂不可用"));
        }

        try {
            result.put("latestLearningPathTask", latestLearningPathTask(studentId, courses));
        } catch (Exception e) {
            result.put("latestLearningPathTask", null);
            partialFailures.add(Map.of("module", "learningPath", "message", "学习路径暂不可用"));
        }

        CourseCompletionDTO currentCourse = courses.isEmpty() ? null : courses.get(0);
        result.put("currentSection", null);
        result.put("recommendedNextAction", recommendedNextAction(currentCourse));
        result.put("assistantPromptSuggestions", List.of("帮我总结当前小节", "讲解我的薄弱点"));
        result.put("digitalHumanEntry", Map.of("available", false, "label", "数字人讲解"));
        result.put("recommendedResources", List.of());
        result.put("partialFailures", partialFailures);
        return ResponseVO.ok(result);
    }

    /** 将 CurrentUserDTO 转换为小程序端用户展示格式 */
    private Map<String, Object> currentUserMap(CurrentUserDTO user, String profileStatus) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (user == null) {
            result.put("name", "同学");
            result.put("profileStatus", profileStatus);
            return result;
        }
        result.put("id", user.getId());
        result.put("type", user.getType());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("avatarUrl", user.getAvatarUrl());
        result.put("tel", user.getTel());
        result.put("email", user.getEmail());
        result.put("name", defaultString(user.getNickname(), user.getUsername(), "同学"));
        result.put("profileStatus", profileStatus);
        return result;
    }

    /** 统计错题中不重复的知识点数量（弱项指标） */
    private int weakPointCount(List<QuestionTestRecord> wrongQuestions) {
        return (int) wrongQuestions.stream()
                .map(QuestionTestRecord::getKnowledgePoint)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .count();
    }

    /**
     * 获取学习路径中最新的高优先级任务
     * <p>
     * 从个人学习路径中按阶段遍历，优先返回 priority 为 "high" 的任务；
     * 若无高优先级任务则返回第一个任务作为兜底。
     */
    private Map<String, Object> latestLearningPathTask(Integer studentId, List<CourseCompletionDTO> courses) throws Exception {
        LearningPath path = learningPathService.getLatestByUserIdAndType(studentId, "personal");
        if (path == null || path.getPathContent() == null || path.getPathContent().isBlank()) {
            return null;
        }
        LearningPathDTO dto = objectMapper.readValue(path.getPathContent(), LearningPathDTO.class);
        List<LearningPathDTO.YearPlan> yearPlans = dto.getYearPlans() == null ? List.of() : dto.getYearPlans();
        Map<String, Integer> courseIdsByName = courses.stream()
                .filter(course -> course.getCourseName() != null && course.getCourseId() != null)
                .collect(Collectors.toMap(CourseCompletionDTO::getCourseName, CourseCompletionDTO::getCourseId, (first, ignored) -> first));

        Map<String, Object> fallback = null;
        for (int stageIndex = 0; stageIndex < yearPlans.size(); stageIndex++) {
            LearningPathDTO.YearPlan stage = yearPlans.get(stageIndex);
            List<LearningPathDTO.CoursePlan> tasks = stage.getCourses() == null ? List.of() : stage.getCourses();
            for (LearningPathDTO.CoursePlan task : tasks) {
                Map<String, Object> mobileTask = toMobileTask(path, stageIndex + 1, stage, task, courseIdsByName);
                if (fallback == null) {
                    fallback = mobileTask;
                }
                if (isHighPriority(task.getPriority())) {
                    return mobileTask;
                }
            }
        }
        return fallback;
    }

    /** 将学习路径中的单个课程任务转换为小程序端展示格式 */
    private Map<String, Object> toMobileTask(LearningPath path,
                                             int stageIndex,
                                             LearningPathDTO.YearPlan stage,
                                             LearningPathDTO.CoursePlan task,
                                             Map<String, Integer> courseIdsByName) {
        String courseName = task.getCourseName();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", "path-" + path.getId() + "-stage-" + stageIndex + "-" + Math.abs(Objects.hashCode(courseName)));
        result.put("courseId", courseIdsByName.get(courseName));
        result.put("sectionId", null);
        result.put("courseTitle", defaultString(courseName, "未命名课程"));
        result.put("priority", defaultString(task.getPriority(), "medium"));
        result.put("rationale", defaultString(task.getReason(), task.getDescription(), stage.getDescription(), "根据学习路径推荐。"));
        result.put("stageTitle", defaultString(stage.getYear(), "Stage " + stageIndex));
        result.put("tags", List.of(defaultString(task.getPriority(), "medium")));
        return result;
    }

    /**
     * 生成推荐的下一步操作
     * <p>
     * 若有当前课程则推荐继续学习该课程，否则推荐浏览课程列表。
     */
    private Map<String, Object> recommendedNextAction(CourseCompletionDTO currentCourse) {
        if (currentCourse == null || currentCourse.getCourseId() == null) {
            return Map.of(
                    "actionType", "OPEN_COURSE_LIST",
                    "label", "去看课程",
                    "text", "去看课程",
                    "url", "/pages/course/list");
        }
        String url = "/pages/course/workspace?courseId=" + currentCourse.getCourseId();
        String text = "继续学习《" + defaultString(currentCourse.getCourseName(), "当前课程") + "》";
        return Map.of(
                "actionType", "CONTINUE_LEARNING",
                "label", text,
                "text", text,
                "url", url);
    }

    private boolean isHighPriority(String priority) {
        return priority != null && ("high".equalsIgnoreCase(priority) || "高".equals(priority) || "高优先".equals(priority));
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
