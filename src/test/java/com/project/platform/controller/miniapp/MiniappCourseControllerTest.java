package com.project.platform.controller.miniapp;

import com.project.platform.agents.config.utils.Tools;
import com.project.platform.entity.LearningActionEvent;
import com.project.platform.entity.StudentSectionProgress;
import com.project.platform.mapper.ChapterMapper;
import com.project.platform.mapper.SectionMapper;
import com.project.platform.service.CourseService;
import com.project.platform.service.LearningWorkspaceService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ResponseVO;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MiniappCourseControllerTest {

    @Test
    void completeSectionUsesCurrentStudentAndRecordsMiniappEvent() {
        MiniappCurrentStudentResolver resolver = mock(MiniappCurrentStudentResolver.class);
        CourseService courseService = mock(CourseService.class);
        ChapterMapper chapterMapper = mock(ChapterMapper.class);
        SectionMapper sectionMapper = mock(SectionMapper.class);
        LearningWorkspaceService learningWorkspaceService = mock(LearningWorkspaceService.class);
        Tools tools = mock(Tools.class);
        when(resolver.currentStudentId()).thenReturn(9);
        StudentSectionProgress progress = new StudentSectionProgress();
        progress.setStudentId(9);
        progress.setSectionId(30);
        when(learningWorkspaceService.markSectionCompleted(9, 30, true)).thenReturn(progress);
        MiniappCourseController controller = new MiniappCourseController(
                resolver, courseService, chapterMapper, sectionMapper, learningWorkspaceService, tools);

        ResponseVO<StudentSectionProgress> response = controller.completeSection(Map.of(
                "studentId", 999,
                "courseId", 10,
                "sectionId", 30,
                "idempotencyKey", "section-complete-1"));

        assertEquals(9, response.getData().getStudentId());
        verify(learningWorkspaceService).recordEvent(argThat((LearningActionEvent event) ->
                Integer.valueOf(9).equals(event.getStudentId())
                        && Integer.valueOf(10).equals(event.getCourseId())
                        && Integer.valueOf(30).equals(event.getSectionId())
                        && "SECTION_COMPLETED".equals(event.getEventType())
                        && "WECHAT_MINIPROGRAM".equals(event.getClientSource())
                        && "section-complete-1".equals(event.getIdempotencyKey())));
        verify(learningWorkspaceService).markSectionCompleted(9, 30, true);
    }
}
