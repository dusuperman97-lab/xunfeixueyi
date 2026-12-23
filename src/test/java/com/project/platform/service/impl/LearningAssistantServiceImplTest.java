package com.project.platform.service.impl;

import com.project.platform.dto.learning.LearningAssistantContextDTO;
import com.project.platform.dto.learning.LearningAssistantContextRequest;
import com.project.platform.dto.learning.LearningContextDTO;
import com.project.platform.dto.learning.RecommendedActionDTO;
import com.project.platform.entity.ResourcePush;
import com.project.platform.entity.StudentProfile;
import com.project.platform.entity.StudentSectionProgress;
import com.project.platform.service.LearningWorkspaceService;
import com.project.platform.service.ResourcePushService;
import com.project.platform.service.StudentProfileService;
import com.project.platform.vo.StudentProfileDashboardVO;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

class LearningAssistantServiceImplTest {

    @Test
    void buildsRealAssistantContextFromLearningProgressProfileStatsAndResources() {
        LearningWorkspaceService workspaceService = mock(LearningWorkspaceService.class);
        StudentProfileService profileService = mock(StudentProfileService.class);
        ResourcePushService resourcePushService = mock(ResourcePushService.class);
        LearningAssistantServiceImpl service =
                new LearningAssistantServiceImpl(workspaceService, profileService, resourcePushService);

        LearningContextDTO learningContext = learningContext();
        when(workspaceService.getContext(101, 10, 30, "practice", "polymorphism"))
                .thenReturn(learningContext);
        when(profileService.getProfileByStudentId(101)).thenReturn(profile());
        when(profileService.getDashboard(101)).thenReturn(dashboard());
        ResourcePush remedial = resource("Polymorphism remedial guide");
        when(resourcePushService.listContextualResources(101, 10, 20, 30, "polymorphism"))
                .thenReturn(List.of(remedial));

        LearningAssistantContextRequest request = new LearningAssistantContextRequest();
        request.setCourseId(10);
        request.setSectionId(30);
        request.setActiveModule("practice");
        request.setActiveKnowledgePoint("polymorphism");

        LearningAssistantContextDTO result = service.getContext(101, request);

        assertTrue(result.isLearningContextAvailable());
        assertEquals(101, result.getStudentId());
        assertEquals("Java", result.getCourseName());
        assertEquals(List.of("polymorphism"), result.getWeakKnowledgePoints());
        assertEquals("示例驱动", result.getProfileSummary().getPreferredStyle());
        assertEquals(72, result.getProfileSummary().getOverallScore());
        assertEquals(1, result.getContextualResources().size());
        assertEquals("Polymorphism remedial guide", result.getContextualResources().get(0).getTitle());
        assertTrue(result.getTips().stream().anyMatch(tip -> tip.getText().contains("polymorphism")));
        assertTrue(result.getTips().stream().anyMatch(tip -> tip.getText().contains("示例驱动")));
        assertTrue(result.getActions().stream().anyMatch(action ->
                "ASK_COURSE_AGENT".equals(action.getActionType())
                        && "/course/digital-human/chat".equals(action.getEndpoint())));
        assertTrue(result.getActions().stream().anyMatch(action ->
                "REMEDIAL_RESOURCE".equals(action.getActionType())
                        && "resource".equals(action.getTargetModule())
                        && "polymorphism".equals(action.getKnowledgePoint())));
    }

    @Test
    void stillReturnsProfileDrivenActionsWhenNoCourseSectionContextExists() {
        LearningWorkspaceService workspaceService = mock(LearningWorkspaceService.class);
        StudentProfileService profileService = mock(StudentProfileService.class);
        ResourcePushService resourcePushService = mock(ResourcePushService.class);
        LearningAssistantServiceImpl service =
                new LearningAssistantServiceImpl(workspaceService, profileService, resourcePushService);
        when(profileService.getProfileByStudentId(101)).thenReturn(profile());
        when(profileService.getDashboard(101)).thenReturn(dashboard());

        LearningAssistantContextDTO result =
                service.getContext(101, new LearningAssistantContextRequest());

        assertFalse(result.isLearningContextAvailable());
        assertEquals("通过项目掌握 Java", result.getProfileSummary().getLearningGoal());
        assertNotNull(result.getTips());
        assertTrue(result.getActions().stream().anyMatch(action ->
                "PROFILE_DASHBOARD".equals(action.getActionType())
                        && "/student/new-profile".equals(action.getRoute())));
        verify(workspaceService, never()).getContext(any(), any(), any(), any(), any());
    }

    private LearningContextDTO learningContext() {
        StudentSectionProgress progress = StudentSectionProgress.create(101, 10, 20, 30);
        progress.setWeakKnowledgePoints(List.of("polymorphism"));
        progress.setRecommendedNextAction("REMEDIAL_RESOURCE");

        LearningContextDTO context = new LearningContextDTO();
        context.setStudentId(101);
        context.setCourseId(10);
        context.setCourseName("Java");
        context.setChapterId(20);
        context.setChapterName("Object Oriented");
        context.setSectionId(30);
        context.setSectionName("Polymorphism");
        context.setActiveModule("practice");
        context.setActiveKnowledgePoint("polymorphism");
        context.setProgressSummary(progress);
        context.setWeakKnowledgePoints(List.of("polymorphism"));
        context.setNextRecommendedAction(new RecommendedActionDTO(
                "REMEDIAL_RESOURCE", "Review remedial resources", "resource", 30, "polymorphism"));
        return context;
    }

    private StudentProfile profile() {
        StudentProfile profile = new StudentProfile();
        profile.setStudentId(101);
        profile.setLearningGoal("通过项目掌握 Java");
        profile.setLearningStyle("项目实践");
        profile.setPreferredStyle("示例驱动");
        profile.setWeaknessPoints("[\"polymorphism\"]");
        return profile;
    }

    private StudentProfileDashboardVO dashboard() {
        StudentProfileDashboardVO dashboard = new StudentProfileDashboardVO();
        StudentProfileDashboardVO.StatsOverview stats = new StudentProfileDashboardVO.StatsOverview();
        stats.setOverallScore(72);
        stats.setStudyMinutes(45);
        stats.setConcentration(83);
        stats.setKnowledgeMastery(68);
        stats.setRiskWarning("正常");
        dashboard.setStatsOverview(stats);
        return dashboard;
    }

    private ResourcePush resource(String title) {
        ResourcePush resource = new ResourcePush();
        resource.setId(501);
        resource.setCourseId(10);
        resource.setChapterId(20);
        resource.setSectionId(30);
        resource.setTitle(title);
        resource.setUrl("https://example.test/poly");
        resource.setResourceType("TEXTBOOK");
        return resource;
    }
}
