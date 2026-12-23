package com.project.platform.controller.miniapp;

import com.project.platform.agents.config.utils.Tools;
import com.project.platform.dto.CourseCompletionDTO;
import com.project.platform.dto.learning.KnowledgePointSummaryDTO;
import com.project.platform.dto.learning.RecommendedActionDTO;
import com.project.platform.dto.learning.SectionLearningOverviewDTO;
import com.project.platform.entity.Chapter;
import com.project.platform.entity.Course;
import com.project.platform.entity.LearningActionEvent;
import com.project.platform.entity.Section;
import com.project.platform.entity.StudentSectionProgress;
import com.project.platform.mapper.ChapterMapper;
import com.project.platform.mapper.SectionMapper;
import com.project.platform.service.CourseService;
import com.project.platform.service.LearningWorkspaceService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ResponseVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 微信小程序课程控制器
 * <p>
 * 提供小程序端的课程学习功能，包括：
 * <ul>
 *   <li>课程列表与完成度查询</li>
 *   <li>课程工作区（章节、小节、学习概览）</li>
 *   <li>小节完成状态标记</li>
 * </ul>
 */
@RestController
@RequestMapping("/miniapp/courses")
public class MiniappCourseController {

    /** 当前登录学生解析器 */
    private final MiniappCurrentStudentResolver currentStudentResolver;
    /** 课程服务 */
    private final CourseService courseService;
    /** 章节 Mapper */
    private final ChapterMapper chapterMapper;
    /** 小节 Mapper */
    private final SectionMapper sectionMapper;
    /** 学习工作区服务 */
    private final LearningWorkspaceService learningWorkspaceService;
    /** 通用工具类 */
    private final Tools tools;

    public MiniappCourseController(MiniappCurrentStudentResolver currentStudentResolver,
                                   CourseService courseService,
                                   ChapterMapper chapterMapper,
                                   SectionMapper sectionMapper,
                                   LearningWorkspaceService learningWorkspaceService,
                                   Tools tools) {
        this.currentStudentResolver = currentStudentResolver;
        this.courseService = courseService;
        this.chapterMapper = chapterMapper;
        this.sectionMapper = sectionMapper;
        this.learningWorkspaceService = learningWorkspaceService;
        this.tools = tools;
    }

    /**
     * 获取学生课程列表
     * <p>
     * 返回所有已选课程的完成度概览。
     */
    @GetMapping
    public ResponseVO<Map<String, Object>> courses() {
        Integer studentId = currentStudentResolver.currentStudentId();
        List<CourseCompletionDTO> completions = courseService.getUserCoursesCompletion(studentId);
        completions = completions == null ? List.of() : completions;
        return ResponseVO.ok(Map.of("list", completions, "total", completions.size()));
    }

    /**
     * 获取课程工作区详情
     * <p>
     * 聚合返回课程信息、章节结构、当前小节内容、学习概览、
     * 知识点标签、下一步推荐动作等，是小程序课程学习的核心接口。
     *
     * @param courseId     课程 ID
     * @param sectionId    指定小节 ID（可选，未指定则取第一个小节）
     * @param routeContext 路由上下文（用于前端导航）
     */
    @GetMapping("/{courseId}/workspace")
    public ResponseVO<Map<String, Object>> workspace(@PathVariable Integer courseId,
                                                     @RequestParam(required = false) Integer sectionId,
                                                     @RequestParam(required = false) String routeContext) {
        Integer studentId = currentStudentResolver.currentStudentId();
        Course course = courseService.selectById(courseId);
        List<Chapter> chapters = chapterMapper.listByCourseId(courseId);
        chapters = chapters == null ? List.of() : chapters;
        for (Chapter chapter : chapters) {
            List<Section> sections = sectionMapper.listByChapterId(chapter.getId());
            chapter.setSectionList(sections == null ? List.of() : sections);
        }
        Section currentSection = resolveSection(chapters, sectionId);
        SectionLearningOverviewDTO overview = null;
        if (currentSection != null) {
            overview = learningWorkspaceService.getSectionOverview(studentId, courseId, currentSection.getId(), "miniapp-course", null);
        }
        String sectionContent = currentSection == null ? "" : tools.readContentFromFile(currentSection.getContentUrl());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("course", mobileCourse(course));
        result.put("chapters", mobileChapters(chapters));
        result.put("currentSection", mobileSection(currentSection, overview, sectionContent));
        result.put("sectionContent", sectionContent);
        result.put("sectionOverview", overview);
        result.put("learningContext", overview == null ? null : overview);
        result.put("knowledgePointTags", knowledgePointTags(overview));
        result.put("nextAction", mobileNextAction(overview == null ? null : overview.getNextRecommendedAction(), courseId,
                currentSection == null ? null : currentSection.getId()));
        result.put("digitalHumanEntry", Map.of("available", false, "label", "数字人讲解"));
        result.put("routeContext", routeContext);
        result.put("partialFailures", List.of());
        return ResponseVO.ok(result);
    }

    /**
     * 标记小节完成/重开
     * <p>
     * 根据 completed 参数决定是标记完成还是重新打开小节。
     * 同时记录学习行为事件，用于画像分析和学习路径推荐。
     *
     * @param payload 包含 sectionId、courseId、chapterId、completed、idempotencyKey 等字段
     */
    @PostMapping("/sections/complete")
    public ResponseVO<StudentSectionProgress> completeSection(@RequestBody Map<String, Object> payload) {
        Integer studentId = currentStudentResolver.currentStudentId();
        payload = payload == null ? Map.of() : payload;
        Integer sectionId = asInt(payload.get("sectionId"));
        Integer courseId = asInt(payload.get("courseId"));
        Integer chapterId = asInt(payload.get("chapterId"));
        boolean completed = !"false".equals(String.valueOf(payload.getOrDefault("completed", true)));
        LearningActionEvent event = new LearningActionEvent();
        event.setStudentId(studentId);
        event.setCourseId(courseId);
        event.setChapterId(chapterId);
        event.setSectionId(sectionId);
        event.setEventType(completed ? "SECTION_COMPLETED" : "SECTION_REOPENED");
        event.setTriggerSource("MINIAPP_COURSE_WORKSPACE");
        event.setClientSource("WECHAT_MINIPROGRAM");
        event.setIdempotencyKey(asString(payload.get("idempotencyKey")));
        learningWorkspaceService.recordEvent(event);
        return ResponseVO.ok(learningWorkspaceService.markSectionCompleted(studentId, sectionId, completed));
    }

    /**
     * 从章节列表中定位指定小节
     * <p>
     * 若 sectionId 为 null，则返回第一个章节的第一个小节。
     */
    private Section resolveSection(List<Chapter> chapters, Integer sectionId) {
        for (Chapter chapter : chapters) {
            for (Section section : chapter.getSectionList()) {
                if (sectionId == null || sectionId.equals(section.getId())) {
                    return section;
                }
            }
        }
        return null;
    }

    /** 将 Course 实体转换为小程序端展示格式 */
    private Map<String, Object> mobileCourse(Course course) {
        if (course == null) {
            return null;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", course.getId());
        result.put("courseId", course.getId());
        result.put("title", defaultString(course.getCourseName(), "未命名课程"));
        result.put("courseName", course.getCourseName());
        result.put("description", course.getDescription());
        result.put("chapterCount", course.getChapterCount());
        return result;
    }

    /** 将章节列表转换为小程序端展示格式，含嵌套的小节信息 */
    private List<Map<String, Object>> mobileChapters(List<Chapter> chapters) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Chapter chapter : chapters) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", chapter.getId());
            item.put("courseId", chapter.getCourseId());
            item.put("chapterName", chapter.getChapterName());
            item.put("title", defaultString(chapter.getChapterName(), "未命名章节"));
            item.put("sortOrder", chapter.getSortOrder());
            item.put("sectionList", chapter.getSectionList());
            item.put("sections", mobileSections(chapter.getSectionList()));
            result.add(item);
        }
        return result;
    }

    /** 将小节列表批量转换为小程序端展示格式（不包含学习概览信息） */
    private List<Map<String, Object>> mobileSections(List<Section> sections) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Section section : sections == null ? List.<Section>of() : sections) {
            result.add(mobileSection(section, null, null));
        }
        return result;
    }

    /**
     * 将小节转换为小程序端展示格式
     * <p>
     * 综合实体字段和学习概览数据，计算完成状态和掌握度。
     *
     * @param section  小节实体
     * @param overview 学习概览（含进度数据）
     * @param content  小节内容文本
     */
    private Map<String, Object> mobileSection(Section section, SectionLearningOverviewDTO overview, String content) {
        if (section == null) {
            return null;
        }
        boolean completed = Boolean.TRUE.equals(section.getIsCompleted());
        StudentSectionProgress progress = overview == null ? null : overview.getProgress();
        if (progress != null) {
            completed = completed || progress.isCompleted();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", section.getId());
        result.put("sectionId", section.getId());
        result.put("chapterId", section.getChapterId());
        result.put("sectionName", section.getSectionName());
        result.put("title", defaultString(section.getSectionName(), "未命名小节"));
        result.put("videoUrl", section.getVideoUrl());
        result.put("imageUrl", section.getImagUrl());
        result.put("contentUrl", section.getContentUrl());
        result.put("duration", section.getDuration());
        result.put("isCompleted", section.getIsCompleted());
        result.put("completed", completed);
        result.put("status", completed ? "已完成" : "进行中");
        result.put("mastery", mastery(progress, completed));
        result.put("content", content == null ? "" : content);
        return result;
    }

    /**
     * 从学习概览中提取知识点标签列表
     * <p>
     * 合并已掌握知识点和薄弱知识点，去重后返回。
     */
    private List<String> knowledgePointTags(SectionLearningOverviewDTO overview) {
        if (overview == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (KnowledgePointSummaryDTO item : overview.getKnowledgePoints() == null ? List.<KnowledgePointSummaryDTO>of() : overview.getKnowledgePoints()) {
            if (item.getKnowledgePoint() != null && !item.getKnowledgePoint().isBlank()) {
                result.add(item.getKnowledgePoint());
            }
        }
        for (String item : overview.getWeakKnowledgePoints() == null ? List.<String>of() : overview.getWeakKnowledgePoints()) {
            if (item != null && !item.isBlank() && !result.contains(item)) {
                result.add(item);
            }
        }
        return result;
    }

    /**
     * 生成小程序端的"下一步推荐动作"
     * <p>
     * 若有推荐动作则使用推荐的 label 和 sectionId，
     * 否则默认跳转到题库练习页面。
     */
    private Map<String, Object> mobileNextAction(RecommendedActionDTO action, Integer courseId, Integer sectionId) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (action != null) {
            result.put("actionType", action.getActionType());
            result.put("label", action.getLabel());
            result.put("targetModule", action.getTargetModule());
            result.put("knowledgePoint", action.getKnowledgePoint());
            result.put("sectionId", action.getSectionId());
        }
        String label = action == null ? "完成本小节练习" : defaultString(action.getLabel(), "继续学习");
        Integer targetSectionId = action != null && action.getSectionId() != null ? action.getSectionId() : sectionId;
        result.put("text", label);
        result.put("url", "/pages/question-bank/practice?courseId=" + defaultString(String.valueOf(courseId), "")
                + (targetSectionId == null ? "" : "&sectionId=" + targetSectionId));
        return result;
    }

    /**
     * 计算小节掌握度（0-100）
     * <ul>
     *   <li>100：已完成</li>
     *   <li>80：练习已完成</li>
     *   <li>40：内容已查看</li>
     *   <li>0：未开始</li>
     * </ul>
     */
    private int mastery(StudentSectionProgress progress, boolean completed) {
        if (completed) {
            return 100;
        }
        if (progress == null) {
            return 0;
        }
        if (progress.isPracticeCompleted()) {
            return 80;
        }
        if (progress.isContentViewed()) {
            return 40;
        }
        return 0;
    }

    private Integer asInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        return value == null ? null : Integer.valueOf(value.toString());
    }

    private String asString(Object value) {
        return value == null ? null : value.toString();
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
