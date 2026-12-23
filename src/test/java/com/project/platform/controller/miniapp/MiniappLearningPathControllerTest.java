package com.project.platform.controller.miniapp;

import com.project.platform.dto.CourseCompletionDTO;
import com.project.platform.entity.LearningPath;
import com.project.platform.service.CourseService;
import com.project.platform.service.LearningPathService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ResponseVO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MiniappLearningPathControllerTest {

    @Test
    void summaryUsesCurrentStudentAndMapsCourseIdsWithoutGeneratingAiPath() {
        MiniappCurrentStudentResolver resolver = mock(MiniappCurrentStudentResolver.class);
        LearningPathService learningPathService = mock(LearningPathService.class);
        CourseService courseService = mock(CourseService.class);
        when(resolver.currentStudentId()).thenReturn(9);
        LearningPath path = new LearningPath();
        path.setId(3);
        path.setPathType("personal");
        path.setPathContent("""
                {
                  "pathName": "Personal route",
                  "aiAnalysis": "Based on recent practice.",
                  "yearPlans": [
                    {
                      "year": "Stage 1",
                      "description": "Close weak points",
                      "courses": [
                        {
                          "courseName": "Math Limits",
                          "priority": "high",
                          "reason": "Wrong questions are concentrated here.",
                          "description": "Limits basics"
                        }
                      ]
                    }
                  ]
                }
                """);
        when(learningPathService.getLatestByUserIdAndType(9, "personal")).thenReturn(path);
        when(courseService.getUserCoursesCompletion(9)).thenReturn(List.of(
                new CourseCompletionDTO(12, "Math Limits", "Limits basics", 1, 3, 1, 33.3, "IN_PROGRESS")));
        MiniappLearningPathController controller =
                new MiniappLearningPathController(resolver, learningPathService, courseService);

        ResponseVO<Map<String, Object>> response = controller.summary();

        Map<String, Object> summary = (Map<String, Object>) response.getData().get("summary");
        List<Map<String, Object>> stages = (List<Map<String, Object>>) response.getData().get("stages");
        List<Map<String, Object>> tasks = (List<Map<String, Object>>) stages.get(0).get("tasks");
        assertEquals("Personal route", summary.get("title"));
        assertEquals(12, tasks.get(0).get("courseId"));
        verify(learningPathService).getLatestByUserIdAndType(9, "personal");
        verify(courseService).getUserCoursesCompletion(9);
    }

    @Test
    void deleteRemovesPathById() {
        MiniappCurrentStudentResolver resolver = mock(MiniappCurrentStudentResolver.class);
        LearningPathService learningPathService = mock(LearningPathService.class);
        CourseService courseService = mock(CourseService.class);
        MiniappLearningPathController controller =
                new MiniappLearningPathController(resolver, learningPathService, courseService);

        ResponseVO<Void> response = controller.deletePath(777);

        assertEquals(200, response.getCode());
        verify(learningPathService).deleteById(777);
    }
}
