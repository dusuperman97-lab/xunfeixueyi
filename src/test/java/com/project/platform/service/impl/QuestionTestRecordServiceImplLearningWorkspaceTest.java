package com.project.platform.service.impl;

import com.project.platform.entity.QuestionTestRecord;
import com.project.platform.entity.Section;
import com.project.platform.mapper.KnowledgePointStatsMapper;
import com.project.platform.mapper.QuestionTestRecordMapper;
import com.project.platform.mapper.SectionTestSummaryMapper;
import com.project.platform.service.LearningWorkspaceService;
import com.project.platform.service.SectionService;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QuestionTestRecordServiceImplLearningWorkspaceTest {

    @Test
    void saveTestRecordsReportsPracticeSubmissionToLearningWorkspace() {
        QuestionTestRecordMapper testRecordMapper = mock(QuestionTestRecordMapper.class);
        KnowledgePointStatsMapper knowledgePointStatsMapper = mock(KnowledgePointStatsMapper.class);
        SectionTestSummaryMapper sectionTestSummaryMapper = mock(SectionTestSummaryMapper.class);
        SectionService sectionService = mock(SectionService.class);
        LearningWorkspaceService learningWorkspaceService = mock(LearningWorkspaceService.class);
        QuestionTestRecordServiceImpl service = new QuestionTestRecordServiceImpl();
        ReflectionTestUtils.setField(service, "testRecordMapper", testRecordMapper);
        ReflectionTestUtils.setField(service, "knowledgePointStatsMapper", knowledgePointStatsMapper);
        ReflectionTestUtils.setField(service, "sectionTestSummaryMapper", sectionTestSummaryMapper);
        ReflectionTestUtils.setField(service, "sectionService", sectionService);
        ReflectionTestUtils.setField(service, "learningWorkspaceService", learningWorkspaceService);

        List<QuestionTestRecord> records = List.of(
                record(9, 1, 30, "polymorphism", false),
                record(9, 1, 30, "encapsulation", true));
        when(testRecordMapper.selectAccuracyByKnowledgePoint(9, 30))
                .thenReturn(List.of(Map.of(
                        "knowledgePoint", "polymorphism",
                        "totalCount", 1,
                        "correctCount", 0,
                        "wrongCount", 1,
                        "accuracyRate", new BigDecimal("0.00"))));
        Section section = new Section();
        section.setId(30);
        section.setSectionName("Polymorphism");
        when(sectionService.selectById(30)).thenReturn(section);

        service.saveTestRecords(records);

        verify(learningWorkspaceService).recordPracticeSubmission(eq(9), eq(1), eq(30), eq(records));
    }

    private QuestionTestRecord record(Integer userId, Integer courseId, Integer sectionId,
                                      String knowledgePoint, boolean correct) {
        QuestionTestRecord record = new QuestionTestRecord();
        record.setUserId(userId);
        record.setCourseId(courseId);
        record.setSectionId(sectionId);
        record.setQuestionId(correct ? 2 : 1);
        record.setKnowledgePoint(knowledgePoint);
        record.setIsCorrect(correct);
        record.setUserAnswer(correct ? "A" : "B");
        record.setScore(correct ? BigDecimal.ONE : BigDecimal.ZERO);
        record.setTimeSpent(10);
        record.setTestBatchNo("batch-1");
        record.setCreateTime(LocalDateTime.now());
        return record;
    }
}
