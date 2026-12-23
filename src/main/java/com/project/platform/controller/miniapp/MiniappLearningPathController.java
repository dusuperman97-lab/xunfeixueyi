package com.project.platform.controller.miniapp;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.platform.dto.CourseCompletionDTO;
import com.project.platform.dto.LearningPathDTO;
import com.project.platform.entity.LearningPath;
import com.project.platform.exception.CustomException;
import com.project.platform.service.CourseService;
import com.project.platform.service.LearningPathService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ResponseVO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/miniapp/learning-path")
public class MiniappLearningPathController {

    private final MiniappCurrentStudentResolver currentStudentResolver;
    private final LearningPathService learningPathService;
    private final CourseService courseService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public MiniappLearningPathController(MiniappCurrentStudentResolver currentStudentResolver,
                                         LearningPathService learningPathService,
                                         CourseService courseService) {
        this.currentStudentResolver = currentStudentResolver;
        this.learningPathService = learningPathService;
        this.courseService = courseService;
    }

    @GetMapping("/summary")
    public ResponseVO<Map<String, Object>> summary() {
        Integer studentId = currentStudentResolver.currentStudentId();
        LearningPath path = learningPathService.getLatestByUserIdAndType(studentId, "personal");
        if (path == null) {
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("summary", null);
            empty.put("stages", List.of());
            empty.put("empty", true);
            return ResponseVO.ok(empty);
        }
        return ResponseVO.ok(toMobilePath(path, courseIdsByName(safeCourseCompletions(studentId))));
    }

    @DeleteMapping("/{id}")
    public ResponseVO<Void> deletePath(@PathVariable Integer id) {
        learningPathService.deleteById(id);
        return ResponseVO.ok(null);
    }

    private List<CourseCompletionDTO> safeCourseCompletions(Integer studentId) {
        List<CourseCompletionDTO> completions = courseService.getUserCoursesCompletion(studentId);
        return completions == null ? List.of() : completions;
    }

    private Map<String, Integer> courseIdsByName(List<CourseCompletionDTO> completions) {
        return completions.stream()
                .filter(course -> course.getCourseName() != null && course.getCourseId() != null)
                .collect(Collectors.toMap(CourseCompletionDTO::getCourseName, CourseCompletionDTO::getCourseId,
                        (first, ignored) -> first));
    }

    private Map<String, Object> toMobilePath(LearningPath path, Map<String, Integer> courseIdsByName) {
        LearningPathDTO dto = parsePath(path);
        List<LearningPathDTO.YearPlan> yearPlans = dto.getYearPlans() == null ? List.of() : dto.getYearPlans();
        List<Map<String, Object>> stages = new ArrayList<>();
        for (int index = 0; index < yearPlans.size(); index++) {
            stages.add(toStage(path, index + 1, yearPlans.get(index), courseIdsByName));
        }
        int courseCount = yearPlans.stream()
                .map(LearningPathDTO.YearPlan::getCourses)
                .filter(Objects::nonNull)
                .mapToInt(List::size)
                .sum();
        long highPriorityCount = yearPlans.stream()
                .map(LearningPathDTO.YearPlan::getCourses)
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .filter(course -> isHighPriority(course.getPriority()))
                .count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("title", defaultString(dto.getPathName(), path.getPathName(), "Personal learning path"));
        summary.put("stages", stages.size());
        summary.put("courseCount", courseCount);
        summary.put("highPriorityCount", highPriorityCount);
        summary.put("evidence", defaultString(dto.getAiAnalysis(), path.getAiAnalysis(), "Loaded from backend learning path data."));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", path.getId());
        result.put("pathType", defaultString(dto.getPathType(), path.getPathType(), "personal"));
        result.put("summary", summary);
        result.put("stages", stages);
        result.put("empty", false);
        return result;
    }

    private Map<String, Object> toStage(LearningPath path,
                                        int stageIndex,
                                        LearningPathDTO.YearPlan yearPlan,
                                        Map<String, Integer> courseIdsByName) {
        List<LearningPathDTO.CoursePlan> courses =
                yearPlan.getCourses() == null ? List.of() : yearPlan.getCourses();
        List<Map<String, Object>> tasks = courses.stream()
                .map(course -> toTask(path, stageIndex, course, courseIdsByName))
                .toList();
        Map<String, Object> stage = new LinkedHashMap<>();
        stage.put("id", "stage-" + stageIndex);
        stage.put("title", defaultString(yearPlan.getYear(), "Stage " + stageIndex));
        stage.put("goal", defaultString(yearPlan.getDescription(), "Complete this stage."));
        stage.put("tasks", tasks);
        return stage;
    }

    private Map<String, Object> toTask(LearningPath path,
                                       int stageIndex,
                                       LearningPathDTO.CoursePlan course,
                                       Map<String, Integer> courseIdsByName) {
        Map<String, Object> task = new LinkedHashMap<>();
        String courseName = course.getCourseName();
        task.put("id", "path-" + path.getId() + "-stage-" + stageIndex + "-" + Math.abs(Objects.hashCode(courseName)));
        task.put("courseId", courseIdsByName.get(courseName));
        task.put("sectionId", null);
        task.put("courseTitle", defaultString(courseName, "Unnamed course"));
        task.put("priority", defaultString(course.getPriority(), "medium"));
        task.put("rationale", defaultString(course.getReason(), course.getDescription(), "No rationale."));
        task.put("tags", List.of(defaultString(course.getPriority(), "medium")));
        return task;
    }

    private LearningPathDTO parsePath(LearningPath path) {
        try {
            LearningPathDTO dto = objectMapper.readValue(path.getPathContent(), LearningPathDTO.class);
            dto.setId(path.getId());
            dto.setPathType(defaultString(dto.getPathType(), path.getPathType(), "personal"));
            return dto;
        } catch (Exception e) {
            throw new CustomException(HttpStatus.INTERNAL_SERVER_ERROR, "miniapp learning path content parse failed");
        }
    }

    private boolean isHighPriority(String priority) {
        return priority != null && ("high".equalsIgnoreCase(priority) || "high priority".equalsIgnoreCase(priority));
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
