package com.project.platform.controller.miniapp;

import com.project.platform.entity.QuestionTestRecord;
import com.project.platform.entity.SectionTestSummary;
import com.project.platform.mapper.SectionTestSummaryMapper;
import com.project.platform.service.ExamSessionService;
import com.project.platform.service.QuestionTestRecordService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ExamSessionVO;
import com.project.platform.vo.ResponseVO;
import com.project.platform.vo.TestHistoryDetailVO;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MiniappQuestionBankControllerTest {

    @Test
    void wrongQuestionsAlwaysUseCurrentStudentAndIgnoreClientUserId() {
        MiniappCurrentStudentResolver resolver = mock(MiniappCurrentStudentResolver.class);
        QuestionTestRecordService testRecordService = mock(QuestionTestRecordService.class);
        ExamSessionService examSessionService = mock(ExamSessionService.class);
        when(resolver.currentStudentId()).thenReturn(9);
        QuestionTestRecord record = new QuestionTestRecord();
        record.setUserId(9);
        when(testRecordService.getWrongQuestions(9, 30)).thenReturn(List.of(record));
        MiniappQuestionBankController controller =
                new MiniappQuestionBankController(resolver, testRecordService, examSessionService,
                        mock(SectionTestSummaryMapper.class));

        ResponseVO<List<QuestionTestRecord>> response = controller.wrongQuestions(999, 30);

        assertEquals(200, response.getCode());
        assertEquals(9, response.getData().get(0).getUserId());
        verify(testRecordService).getWrongQuestions(9, 30);
    }

    @Test
    void examHistoryAndStatisticsAlwaysUseCurrentStudent() {
        MiniappCurrentStudentResolver resolver = mock(MiniappCurrentStudentResolver.class);
        QuestionTestRecordService testRecordService = mock(QuestionTestRecordService.class);
        ExamSessionService examSessionService = mock(ExamSessionService.class);
        when(resolver.currentStudentId()).thenReturn(9);
        SectionTestSummary summary = new SectionTestSummary();
        summary.setUserId(9);
        TestHistoryDetailVO detail = new TestHistoryDetailVO();
        detail.setSummaryId(77L);
        when(examSessionService.getCourseExamHistory(9, 12)).thenReturn(List.of(summary));
        when(examSessionService.getCourseExamHistoryDetail(9, 77)).thenReturn(detail);
        when(testRecordService.getKnowledgePointAccuracy(9, 30)).thenReturn(List.of(Map.of("knowledgePoint", "loops")));
        when(testRecordService.getTestHistory(9, 30)).thenReturn(List.of(Map.of("testBatchNo", "batch-1")));
        MiniappQuestionBankController controller =
                new MiniappQuestionBankController(resolver, testRecordService, examSessionService,
                        mock(SectionTestSummaryMapper.class));

        ResponseVO<List<SectionTestSummary>> history = controller.examHistory(999, 12);
        ResponseVO<TestHistoryDetailVO> historyDetail = controller.examHistoryDetail(999, 77);
        ResponseVO<Map<String, Object>> statistics = controller.statistics(999, 30);

        assertEquals(9, history.getData().get(0).getUserId());
        assertEquals(77L, historyDetail.getData().getSummaryId());
        assertEquals(1, ((List<?>) statistics.getData().get("knowledgePointAccuracy")).size());
        verify(examSessionService).getCourseExamHistory(9, 12);
        verify(examSessionService).getCourseExamHistoryDetail(9, 77);
        verify(testRecordService).getKnowledgePointAccuracy(9, 30);
        verify(testRecordService).getTestHistory(9, 30);
    }

    @Test
    void examStatusAcceptsMiniappSessionIdAlias() {
        MiniappCurrentStudentResolver resolver = mock(MiniappCurrentStudentResolver.class);
        QuestionTestRecordService testRecordService = mock(QuestionTestRecordService.class);
        ExamSessionService examSessionService = mock(ExamSessionService.class);
        when(resolver.currentStudentId()).thenReturn(9);
        ExamSessionVO session = new ExamSessionVO();
        session.setTestBatchNo("batch-1");
        SectionTestSummary summary = new SectionTestSummary();
        summary.setUserId(9);
        summary.setTestBatchNo("batch-1");
        SectionTestSummaryMapper summaryMapper = mock(SectionTestSummaryMapper.class);
        when(summaryMapper.selectByBatchNo("batch-1")).thenReturn(summary);
        when(examSessionService.getSessionStatus("batch-1")).thenReturn(session);
        MiniappQuestionBankController controller =
                new MiniappQuestionBankController(resolver, testRecordService, examSessionService, summaryMapper);

        ResponseVO<ExamSessionVO> response = controller.examStatus("batch-1", null);

        assertEquals("batch-1", response.getData().getTestBatchNo());
        verify(examSessionService).getSessionStatus("batch-1");
    }
}
