package com.project.platform.service.impl;

import com.project.platform.agents.tools.ImageSearchTool2;
import com.project.platform.agents.tools.KnowledgeSearchTool;
import com.project.platform.entity.Chapter;
import com.project.platform.entity.Course;
import com.project.platform.entity.ResourcePush;
import com.project.platform.entity.Section;
import com.project.platform.mapper.ChapterMapper;
import com.project.platform.mapper.CourseMapper;
import com.project.platform.mapper.ResourcePushMapper;
import com.project.platform.mapper.SectionMapper;
import com.project.platform.service.LearningWorkspaceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ResourcePushServiceImplTest {

    @Test
    @Timeout(10)
    void returnsExistingCourseResourcesWithoutSearchingWhenDatabaseHasData() {
        ResourcePushMapper resourcePushMapper = mock(ResourcePushMapper.class);
        KnowledgeSearchTool knowledgeSearchTool = mock(KnowledgeSearchTool.class);
        ImageSearchTool2 imageSearchTool2 = mock(ImageSearchTool2.class);
        ResourcePushServiceImpl service = new ResourcePushServiceImpl();

        ReflectionTestUtils.setField(service, "resourcePushMapper", resourcePushMapper);
        ReflectionTestUtils.setField(service, "knowledgeSearchTool", knowledgeSearchTool);
        ReflectionTestUtils.setField(service, "imageSearchTool2", imageSearchTool2);

        ResourcePush existing = new ResourcePush();
        existing.setId(100);
        existing.setCourseId(1);
        existing.setTitle("cached resource");
        List<ResourcePush> existingResources = List.of(existing);
        when(resourcePushMapper.selectByCourseId(1)).thenReturn(existingResources);

        List<ResourcePush> result = service.searchAndPush(1, 2, 3, "java");

        assertSame(existingResources, result);
        verify(resourcePushMapper).selectByCourseId(1);
        verify(resourcePushMapper, never()).countByCourseIdAndUrl(any(), any());
        verify(resourcePushMapper, never()).insert(any(ResourcePush.class));
        verifyNoInteractions(knowledgeSearchTool, imageSearchTool2);
    }

    @Test
    void buildsContextualKeywordFromMostSpecificLearningContext() {
        ResourcePushServiceImpl service = new ResourcePushServiceImpl();
        CourseMapper courseMapper = mock(CourseMapper.class);
        ChapterMapper chapterMapper = mock(ChapterMapper.class);
        SectionMapper sectionMapper = mock(SectionMapper.class);
        ReflectionTestUtils.setField(service, "courseMapper", courseMapper);
        ReflectionTestUtils.setField(service, "chapterMapper", chapterMapper);
        ReflectionTestUtils.setField(service, "sectionMapper", sectionMapper);

        Course course = new Course();
        course.setId(1);
        course.setCourseName("Java");
        Chapter chapter = new Chapter();
        chapter.setId(2);
        chapter.setChapterName("Object Oriented");
        Section section = new Section();
        section.setId(3);
        section.setSectionName("Inheritance");
        when(courseMapper.selectById(1)).thenReturn(course);
        when(chapterMapper.selectById(2)).thenReturn(chapter);
        when(sectionMapper.selectById(3)).thenReturn(section);

        String keyword = service.buildContextualSearchKeyword(1, 2, 3, "polymorphism");

        assertEquals("Java Object Oriented Inheritance polymorphism", keyword);
    }

    @Test
    void contextualResourcesDeduplicateAndPrioritizeWeakPointRemediation() {
        ResourcePushMapper resourcePushMapper = mock(ResourcePushMapper.class);
        LearningWorkspaceService learningWorkspaceService = mock(LearningWorkspaceService.class);
        ResourcePushServiceImpl service = new ResourcePushServiceImpl();
        ReflectionTestUtils.setField(service, "resourcePushMapper", resourcePushMapper);
        ReflectionTestUtils.setField(service, "learningWorkspaceService", learningWorkspaceService);

        ResourcePush duplicate = resource(1, "https://example.test/poly", "Polymorphism remedial guide", 3);
        ResourcePush duplicateCopy = resource(2, "https://example.test/poly", "Polymorphism remedial guide copy", 3);
        ResourcePush general = resource(3, "https://example.test/encap", "Encapsulation article", 3);
        ResourcePush relatedDifferentSection = resource(4, "https://example.test/poly-video", "Polymorphism video", 99);
        when(resourcePushMapper.selectByCourseId(1))
                .thenReturn(List.of(general, duplicateCopy, relatedDifferentSection, duplicate));
        when(learningWorkspaceService.listWeakKnowledgePoints(7, 3)).thenReturn(List.of("polymorphism"));
        when(learningWorkspaceService.resolveResourceLearningStatus(any(), any())).thenReturn("NOT_STARTED");

        List<ResourcePush> result =
                service.listContextualResources(7, 1, 2, 3, "polymorphism");

        assertEquals(3, result.size());
        assertIterableEquals(
                List.of("https://example.test/poly", "https://example.test/poly-video", "https://example.test/encap"),
                result.stream().map(ResourcePush::getUrl).toList());
        assertEquals("polymorphism", result.get(0).getContextMetadata().getKnowledgePoint());
        assertEquals("REMEDIAL", result.get(0).getContextMetadata().getPurpose());
        assertTrue(result.get(0).getContextMetadata().getRecommendationReason().contains("remedial"));
    }

    @Test
    void contextualResourcesAllowMissingActiveKnowledgePoint() {
        ResourcePushMapper resourcePushMapper = mock(ResourcePushMapper.class);
        LearningWorkspaceService learningWorkspaceService = mock(LearningWorkspaceService.class);
        ResourcePushServiceImpl service = new ResourcePushServiceImpl();
        ReflectionTestUtils.setField(service, "resourcePushMapper", resourcePushMapper);
        ReflectionTestUtils.setField(service, "learningWorkspaceService", learningWorkspaceService);

        ResourcePush general = resource(3, "https://example.test/encap", "Encapsulation article", 3);
        when(resourcePushMapper.selectByCourseId(1)).thenReturn(List.of(general));
        when(learningWorkspaceService.listWeakKnowledgePoints(7, 3)).thenReturn(List.of());
        when(learningWorkspaceService.resolveResourceLearningStatus(any(), any())).thenReturn("NOT_STARTED");

        List<ResourcePush> result = service.listContextualResources(7, 1, 2, 3, null);

        assertEquals(1, result.size());
        assertNull(result.get(0).getContextMetadata().getKnowledgePoint());
    }

    private ResourcePush resource(Integer id, String url, String title, Integer sectionId) {
        ResourcePush resource = new ResourcePush();
        resource.setId(id);
        resource.setCourseId(1);
        resource.setChapterId(2);
        resource.setSectionId(sectionId);
        resource.setResourceType("TEXTBOOK");
        resource.setTitle(title);
        resource.setDescription(title);
        resource.setUrl(url);
        resource.setSource("example");
        return resource;
    }
}
