package com.project.platform.controller.miniapp;

import com.project.platform.dto.ExamStartRequest;
import com.project.platform.dto.ExamSubmitRequest;
import com.project.platform.dto.QuestionTestRecordDTO;
import com.project.platform.dto.SaveAnswerRequest;
import com.project.platform.dto.miniapp.MiniappPracticeSubmitRequest;
import com.project.platform.entity.QuestionTestRecord;
import com.project.platform.entity.SectionTestSummary;
import com.project.platform.exception.CustomException;
import com.project.platform.mapper.SectionTestSummaryMapper;
import com.project.platform.service.ExamSessionService;
import com.project.platform.service.QuestionTestRecordService;
import com.project.platform.service.miniapp.MiniappCurrentStudentResolver;
import com.project.platform.vo.ExamSessionVO;
import com.project.platform.vo.ExamSubmitResultVO;
import com.project.platform.vo.ResponseVO;
import com.project.platform.vo.TestHistoryDetailVO;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/miniapp/question-bank")
public class MiniappQuestionBankController {

    private final MiniappCurrentStudentResolver currentStudentResolver;
    private final QuestionTestRecordService testRecordService;
    private final ExamSessionService examSessionService;
    private final SectionTestSummaryMapper sectionTestSummaryMapper;
    private final Set<String> practiceSubmitKeys = ConcurrentHashMap.newKeySet();

    public MiniappQuestionBankController(MiniappCurrentStudentResolver currentStudentResolver,
                                         QuestionTestRecordService testRecordService,
                                         ExamSessionService examSessionService,
                                         SectionTestSummaryMapper sectionTestSummaryMapper) {
        this.currentStudentResolver = currentStudentResolver;
        this.testRecordService = testRecordService;
        this.examSessionService = examSessionService;
        this.sectionTestSummaryMapper = sectionTestSummaryMapper;
    }

    @GetMapping("/summary")
    public ResponseVO<Map<String, Object>> summary(@RequestParam(required = false) Integer courseId,
                                                   @RequestParam(required = false) Integer sectionId) {
        Integer studentId = currentStudentResolver.currentStudentId();
        List<QuestionTestRecord> wrongQuestions = testRecordService.getWrongQuestions(studentId, sectionId);
        List<QuestionTestRecordDTO> practiceRecords = testRecordService.getPracticeRecords(studentId);
        wrongQuestions = wrongQuestions == null ? List.of() : wrongQuestions;
        practiceRecords = practiceRecords == null ? List.of() : practiceRecords;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("wrongQuestionCount", wrongQuestions.size());
        result.put("weakPointCount", weakPointCount(wrongQuestions));
        result.put("recentPracticeCount", practiceRecords.size());
        result.put("activeSession", courseId == null ? null : examSessionService.getActiveSession(courseId, sectionId));
        return ResponseVO.ok(result);
    }

    @GetMapping("/wrong-questions")
    public ResponseVO<List<QuestionTestRecord>> wrongQuestions(@RequestParam(required = false) Integer userId,
                                                               @RequestParam(required = false) Integer sectionId) {
        Integer studentId = currentStudentResolver.currentStudentId();
        return ResponseVO.ok(testRecordService.getWrongQuestions(studentId, sectionId));
    }

    @GetMapping("/practice/history")
    public ResponseVO<List<QuestionTestRecordDTO>> practiceHistory(@RequestParam(required = false) Integer userId) {
        Integer studentId = currentStudentResolver.currentStudentId();
        List<QuestionTestRecordDTO> records = testRecordService.getPracticeRecords(studentId);
        return ResponseVO.ok(records == null ? List.of() : records);
    }

    @GetMapping("/exam/history")
    public ResponseVO<List<SectionTestSummary>> examHistory(@RequestParam(required = false) Integer userId,
                                                            @RequestParam Integer courseId) {
        Integer studentId = currentStudentResolver.currentStudentId();
        List<SectionTestSummary> records = examSessionService.getCourseExamHistory(studentId, courseId);
        return ResponseVO.ok(records == null ? List.of() : records);
    }

    @GetMapping("/exam/history/{summaryId}")
    public ResponseVO<TestHistoryDetailVO> examHistoryDetail(@RequestParam(required = false) Integer userId,
                                                             @PathVariable Integer summaryId) {
        Integer studentId = currentStudentResolver.currentStudentId();
        return ResponseVO.ok(examSessionService.getCourseExamHistoryDetail(studentId, summaryId));
    }

    @GetMapping("/statistics")
    public ResponseVO<Map<String, Object>> statistics(@RequestParam(required = false) Integer userId,
                                                      @RequestParam(required = false) Integer sectionId) {
        Integer studentId = currentStudentResolver.currentStudentId();
        List<Map<String, Object>> knowledgePointAccuracy =
                testRecordService.getKnowledgePointAccuracy(studentId, sectionId);
        List<Map<String, Object>> testHistory = testRecordService.getTestHistory(studentId, sectionId);
        List<QuestionTestRecord> wrongQuestions = testRecordService.getWrongQuestions(studentId, sectionId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("knowledgePointAccuracy", knowledgePointAccuracy == null ? List.of() : knowledgePointAccuracy);
        result.put("testHistory", testHistory == null ? List.of() : testHistory);
        result.put("wrongQuestionCount", wrongQuestions == null ? 0 : wrongQuestions.size());
        return ResponseVO.ok(result);
    }

    @GetMapping("/exam/active")
    public ResponseVO<ExamSessionVO> activeExam(@RequestParam Integer courseId,
                                                @RequestParam(required = false) Integer sectionId,
                                                @RequestParam(required = false) Integer userId) {
        currentStudentResolver.currentStudentId();
        return ResponseVO.ok(examSessionService.getActiveSession(courseId, sectionId));
    }

    @GetMapping("/exam/status")
    public ResponseVO<ExamSessionVO> examStatus(@RequestParam(required = false) String sessionId,
                                                @RequestParam(required = false) String testBatchNo) {
        Integer studentId = currentStudentResolver.currentStudentId();
        String batchNo = resolveBatchNo(sessionId, testBatchNo);
        SectionTestSummary summary = sectionTestSummaryMapper.selectByBatchNo(batchNo);
        if (summary == null) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "考试会话不存在: " + batchNo);
        }
        if (!studentId.equals(summary.getUserId())) {
            throw new CustomException(HttpStatus.FORBIDDEN, "无权访问该考试会话");
        }
        return ResponseVO.ok(examSessionService.getSessionStatus(batchNo));
    }

    @PostMapping("/practice/start")
    public ResponseVO<ExamSessionVO> startPractice(@RequestBody ExamStartRequest request) {
        currentStudentResolver.currentStudentId();
        if (request == null) {
            request = new ExamStartRequest();
        }
        if (request.getExamType() == null || request.getExamType().isBlank()) {
            request.setExamType("SECTION_PRACTICE");
        }
        return ResponseVO.ok(examSessionService.startExam(request));
    }

    @PostMapping("/exam/save-answer")
    public ResponseVO<Void> saveExamAnswer(@RequestBody SaveAnswerRequest request) {
        currentStudentResolver.currentStudentId();
        if (request == null) {
            request = new SaveAnswerRequest();
        }
        examSessionService.saveAnswer(request);
        return ResponseVO.ok(null);
    }

    @PostMapping("/exam/submit")
    public ResponseVO<ExamSubmitResultVO> submitExamSession(@RequestBody ExamSubmitRequest request) {
        currentStudentResolver.currentStudentId();
        if (request == null) {
            request = new ExamSubmitRequest();
        }
        return ResponseVO.ok(examSessionService.submitExam(request));
    }

    @PostMapping("/practice/submit")
    public ResponseVO<Map<String, Object>> submitPractice(@RequestBody MiniappPracticeSubmitRequest request) {
        Integer studentId = currentStudentResolver.currentStudentId();
        if (request == null) {
            request = new MiniappPracticeSubmitRequest();
        }
        String idempotencyKey = request.getIdempotencyKey();
        if (idempotencyKey != null && !idempotencyKey.isBlank() && !practiceSubmitKeys.add(studentId + ":" + idempotencyKey)) {
            return ResponseVO.ok(Map.of(
                    "duplicate", true,
                    "refreshTargets", List.of("learningContext", "homeSummary", "nextActions")));
        }
        List<QuestionTestRecord> records = request.getRecords() == null ? List.of() : request.getRecords();
        for (QuestionTestRecord record : records) {
            record.setUserId(studentId);
            if (record.getCourseId() == null) {
                record.setCourseId(request.getCourseId());
            }
            if (record.getSectionId() == null) {
                record.setSectionId(request.getSectionId());
            }
        }
        testRecordService.saveTestRecords(records);
        return ResponseVO.ok(Map.of(
                "duplicate", false,
                "refreshTargets", List.of("learningContext", "homeSummary", "courseWorkspace", "questionBank", "nextActions")));
    }

    private int weakPointCount(List<QuestionTestRecord> wrongQuestions) {
        return (int) wrongQuestions.stream()
                .map(QuestionTestRecord::getKnowledgePoint)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .count();
    }

    private String resolveBatchNo(String sessionId, String testBatchNo) {
        if (testBatchNo != null && !testBatchNo.isBlank()) {
            return testBatchNo;
        }
        if (sessionId != null && !sessionId.isBlank()) {
            return sessionId;
        }
        throw new CustomException(HttpStatus.BAD_REQUEST, "考试会话 sessionId 不能为空");
    }
}
