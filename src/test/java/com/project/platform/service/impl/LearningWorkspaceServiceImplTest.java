package com.project.platform.service.impl;

import com.project.platform.dto.learning.SectionLearningOverviewDTO;
import com.project.platform.entity.Chapter;
import com.project.platform.entity.Course;
import com.project.platform.entity.LearningActionEvent;
import com.project.platform.entity.ResourcePush;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LearningWorkspaceServiceImplTest {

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

    private LearningWorkspaceServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new LearningWorkspaceServiceImpl(
                courseMapper, chapterMapper, sectionMapper, questionTestRecordMapper, resourcePushMapper);
    }

    @Test
    void isolatesSectionProgressByStudentWithoutMutatingSharedSection() {
        stubCourseContext();
        when(questionTestRecordMapper.selectAccuracyByKnowledgePoint(101, 30)).thenReturn(List.of());
        when(questionTestRecordMapper.selectAccuracyByKnowledgePoint(202, 30)).thenReturn(List.of());
        when(resourcePushMapper.selectByCourseId(10)).thenReturn(List.of());

        service.recordEvent(event(101, "CONTENT_VIEWED", null, null, null));
        service.recordEvent(event(101, "PRACTICE_SUBMITTED", 0.96, null, null));
        service.recordEvent(event(202, "CONTENT_VIEWED", null, null, null));

        SectionLearningOverviewDTO firstStudent =
                service.getSectionOverview(101, 10, 30, "basic-learning", null);
        SectionLearningOverviewDTO secondStudent =
                service.getSectionOverview(202, 10, 30, "basic-learning", null);

        assertEquals(101, firstStudent.getStudentId());
        assertEquals("MASTERED", firstStudent.getSectionState());
        assertTrue(firstStudent.getProgress().isContentViewed());
        assertTrue(firstStudent.getProgress().isPracticeCompleted());

        assertEquals(202, secondStudent.getStudentId());
        assertEquals("NEEDS_PRACTICE", secondStudent.getSectionState());
        assertTrue(secondStudent.getProgress().isContentViewed());
        assertFalse(secondStudent.getProgress().isPracticeCompleted());
        verify(sectionMapper, never()).updateById(any(Section.class));
    }

    @Test
    void aggregatesWeakKnowledgePointsIntoOverviewAndNextAction() {
        stubCourseContext();
        when(questionTestRecordMapper.selectAccuracyByKnowledgePoint(101, 30))
                .thenReturn(List.of(
                        stat("polymorphism", 3, 1, 2, "33.33"),
                        stat("encapsulation", 3, 3, 0, "100.00")));
        ResourcePush remedial = resource("https://example.test/poly", "Polymorphism remedial guide", 30);
        when(resourcePushMapper.selectByCourseId(10)).thenReturn(List.of(remedial));

        SectionLearningOverviewDTO overview =
                service.getSectionOverview(101, 10, 30, "practice", null);

        assertEquals(List.of("polymorphism"), overview.getWeakKnowledgePoints());
        assertEquals("NEEDS_REVIEW", overview.getSectionState());
        assertEquals("REMEDIAL_RESOURCE", overview.getNextRecommendedAction().getActionType());
        assertEquals(1, overview.getResourceSummary().getRemedialResourceCount());
        assertTrue(overview.getKnowledgePoints().stream()
                .anyMatch(item -> "polymorphism".equals(item.getKnowledgePoint())
                        && "NEEDS_REVIEW".equals(item.getMasteryState())));
    }

    @Test
    void persistsCompletionPerStudentWithoutMutatingSharedSection() {
        stubCourseContext();
        StudentSectionProgressMapper progressMapper = mock(StudentSectionProgressMapper.class);
        ReflectionTestUtils.setField(service, "studentSectionProgressMapper", progressMapper);

        service.markSectionCompleted(101, 30, true);

        verify(progressMapper).upsert(argThat(progress ->
                Integer.valueOf(101).equals(progress.getStudentId())
                        && Integer.valueOf(10).equals(progress.getCourseId())
                        && Integer.valueOf(20).equals(progress.getChapterId())
                        && Integer.valueOf(30).equals(progress.getSectionId())
                        && progress.isCompleted()
                        && "MASTERED".equals(progress.getMasteryState())
        ), anyString());
        verify(sectionMapper, never()).updateById(any(Section.class));
    }

    @Test
    void resolvesResourceLearningStatusFromPersistedEvents() {
        LearningActionEventMapper eventMapper = mock(LearningActionEventMapper.class);
        ReflectionTestUtils.setField(service, "learningActionEventMapper", eventMapper);
        ResourcePush resource = resource("https://example.test/poly", "Polymorphism guide", 30);

        when(eventMapper.countResourceEvents(eq(101), eq(501), eq("https://example.test/poly"),
                eq(List.of("RESOURCE_COMPLETED", "RESOURCE_REVIEWED")))).thenReturn(1);

        assertEquals("COMPLETED", service.resolveResourceLearningStatus(101, resource));
    }

    private void stubCourseContext() {
        Course course = new Course();
        course.setId(10);
        course.setCourseName("Java");
        Chapter chapter = new Chapter();
        chapter.setId(20);
        chapter.setCourseId(10);
        chapter.setChapterName("Object Oriented");
        Section section = new Section();
        section.setId(30);
        section.setChapterId(20);
        section.setSectionName("Polymorphism");
        section.setIsCompleted(true);

        when(courseMapper.selectById(10)).thenReturn(course);
        when(chapterMapper.selectById(20)).thenReturn(chapter);
        when(sectionMapper.selectById(30)).thenReturn(section);
    }

    private LearningActionEvent event(Integer studentId, String eventType, Double accuracyRate,
                                      List<String> weakKnowledgePoints, Integer resourceId) {
        LearningActionEvent event = new LearningActionEvent();
        event.setStudentId(studentId);
        event.setCourseId(10);
        event.setChapterId(20);
        event.setSectionId(30);
        event.setEventType(eventType);
        event.setAccuracyRate(accuracyRate);
        event.setWeakKnowledgePoints(weakKnowledgePoints == null ? new ArrayList<>() : weakKnowledgePoints);
        event.setResourceId(resourceId);
        return event;
    }

    private Map<String, Object> stat(String knowledgePoint, int total, int correct,
                                     int wrong, String accuracyRate) {
        return Map.of(
                "knowledgePoint", knowledgePoint,
                "totalCount", total,
                "correctCount", correct,
                "wrongCount", wrong,
                "accuracyRate", new BigDecimal(accuracyRate));
    }

    private ResourcePush resource(String url, String title, Integer sectionId) {
        ResourcePush resource = new ResourcePush();
        resource.setId(501);
        resource.setCourseId(10);
        resource.setChapterId(20);
        resource.setSectionId(sectionId);
        resource.setTitle(title);
        resource.setUrl(url);
        resource.setResourceType("TEXTBOOK");
        return resource;
    }
}
