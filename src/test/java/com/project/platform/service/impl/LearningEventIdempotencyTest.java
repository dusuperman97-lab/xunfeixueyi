package com.project.platform.service.impl;

import com.project.platform.entity.Chapter;
import com.project.platform.entity.Course;
import com.project.platform.entity.LearningActionEvent;
import com.project.platform.entity.Section;
import com.project.platform.mapper.ChapterMapper;
import com.project.platform.mapper.CourseMapper;
import com.project.platform.mapper.LearningActionEventMapper;
import com.project.platform.mapper.QuestionTestRecordMapper;
import com.project.platform.mapper.ResourcePushMapper;
import com.project.platform.mapper.SectionMapper;
import com.project.platform.mapper.StudentSectionProgressMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningEventIdempotencyTest {

    @Mock
    CourseMapper courseMapper;
    @Mock
    ChapterMapper chapterMapper;
    @Mock
    SectionMapper sectionMapper;
    @Mock
    QuestionTestRecordMapper questionTestRecordMapper;
    @Mock
    ResourcePushMapper resourcePushMapper;
    @Mock
    LearningActionEventMapper learningActionEventMapper;
    @Mock
    StudentSectionProgressMapper studentSectionProgressMapper;

    LearningWorkspaceServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LearningWorkspaceServiceImpl(
                courseMapper, chapterMapper, sectionMapper, questionTestRecordMapper, resourcePushMapper);
        ReflectionTestUtils.setField(service, "learningActionEventMapper", learningActionEventMapper);
        ReflectionTestUtils.setField(service, "studentSectionProgressMapper", studentSectionProgressMapper);
        Course course = new Course();
        course.setId(10);
        course.setCourseName("Java");
        Chapter chapter = new Chapter();
        chapter.setId(20);
        chapter.setCourseId(10);
        chapter.setChapterName("Objects");
        Section section = new Section();
        section.setId(30);
        section.setChapterId(20);
        section.setSectionName("Polymorphism");
        when(courseMapper.selectById(10)).thenReturn(course);
        when(chapterMapper.selectById(20)).thenReturn(chapter);
        when(sectionMapper.selectById(30)).thenReturn(section);
    }

    @Test
    void recordsMiniappClientSourceAndDeduplicatesIdempotencyKey() {
        LearningActionEvent event = new LearningActionEvent();
        event.setStudentId(9);
        event.setCourseId(10);
        event.setChapterId(20);
        event.setSectionId(30);
        event.setEventType("AI_EXPLANATION_REQUESTED");
        event.setTriggerSource("MINIAPP_COURSE_WORKSPACE");
        event.setClientSource("WECHAT_MINIPROGRAM");
        event.setToolType("AI_ASSISTANT");
        event.setIdempotencyKey("event-key-1");
        event.setWeakKnowledgePoints(List.of("polymorphism"));

        service.recordEvent(event);
        service.recordEvent(event);

        assertEquals("WECHAT_MINIPROGRAM", event.getClientSource());
        verify(learningActionEventMapper, times(1)).insert(any(LearningActionEvent.class), any(), any());
        verify(studentSectionProgressMapper, times(2)).upsert(any(), any());
    }
}
