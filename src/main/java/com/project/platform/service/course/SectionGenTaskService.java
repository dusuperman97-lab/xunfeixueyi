package com.project.platform.service.course;

import com.project.platform.context.TokenUsageContext;
import com.project.platform.entity.AiTokenUsage;
import com.project.platform.entity.Chapter;
import com.project.platform.entity.Section;
import com.project.platform.service.ChapterService;
import com.project.platform.service.CourseGenerationService;
import com.project.platform.service.MemberPointsService;
import com.project.platform.service.SectionService;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 小节内容异步生成任务服务
 * <p>
 * 提交整章生成任务后立即返回 taskId，后台线程池并行生成各小节内容，
 * 每完成一节通过 {@link WorkflowSseEmitterService} 推送进度。
 * <p>
 * 设计要点：
 * <ul>
 *   <li>线程池固定 3 线程，避免 DashScope qwen-plus QPS 限流</li>
 *   <li>userId 在提交时显式捕获，异步线程内不依赖 ThreadLocal</li>
 *   <li>单节失败不影响整章；全部失败时退还积分</li>
 * </ul>
 */
@Slf4j
@Service
public class SectionGenTaskService {

    private static final int POOL_SIZE = 3;
    private static final String BIZ_TYPE = "COURSE";
    private static final int POINTS_PER_TASK = 10;

    /** 并发生成线程池 */
    private final ExecutorService executor = Executors.newFixedThreadPool(POOL_SIZE, r -> {
        Thread t = new Thread(r, "section-gen-worker");
        t.setDaemon(true);
        return t;
    });

    /** 任务状态表：taskId -> 状态 */
    private final Map<String, TaskState> tasks = new ConcurrentHashMap<>();

    @Resource
    private CourseGenerationService courseGenerationService;

    @Resource
    private ChapterService chapterService;

    @Resource
    private SectionService sectionService;

    @Resource
    private MemberPointsService memberPointsService;

    @Resource
    private WorkflowSseEmitterService sseEmitterService;

    /**
     * 提交整章异步生成任务
     *
     * @param chapterId 章节ID
     * @param userId    提交用户ID（显式传入，异步线程不依赖 ThreadLocal）
     * @return taskId
     */
    public String submit(Integer chapterId, Integer userId) {
        Chapter chapter = chapterService.selectById(chapterId);
        if (chapter == null) {
            throw new IllegalArgumentException("章节不存在，ID: " + chapterId);
        }
        List<Section> sections = sectionService.listByChapterId(chapterId);
        if (sections == null || sections.isEmpty()) {
            throw new IllegalArgumentException("该章节下没有小节");
        }

        String taskId = "secgen_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        TaskState state = new TaskState(taskId, chapterId, userId, sections.size());
        tasks.put(taskId, state);

        log.info("[小节异步生成] 任务已提交: taskId={}, chapterId={}, userId={}, 小节数={}",
                taskId, chapterId, userId, sections.size());

        CompletableFuture.runAsync(() -> execute(taskId, chapterId, sections), executor)
                .exceptionally(ex -> {
                    log.error("[小节异步生成] 任务异常: taskId={}", taskId, ex);
                    TaskState st = tasks.get(taskId);
                    if (st != null) {
                        st.setStatus(TaskState.STATUS_FAILED);
                    }
                    refundOnce(st, "任务异常: " + ex.getMessage());
                    sseEmitterService.sendAllDone(taskId, 0, sections.size(), "任务执行异常");
                    sseEmitterService.close(taskId);
                    return null;
                });

        return taskId;
    }

    /**
     * 并行生成所有小节，单节失败不影响整体
     */
    private void execute(String taskId, Integer chapterId, List<Section> sections) {
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (Section section : sections) {
            futures.add(CompletableFuture.runAsync(() -> generateOne(taskId, chapterId, section), executor));
        }

        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        } catch (Exception e) {
            log.error("[小节异步生成] 等待子任务失败: taskId={}", taskId, e);
        }

        TaskState state = tasks.get(taskId);
        int success = state != null ? state.getSucceeded().get() : 0;
        int failed = sections.size() - success;

        if (success == 0) {
            if (state != null) {
                state.setStatus(TaskState.STATUS_FAILED);
            }
            refundOnce(state, "全部小节生成失败");
            sseEmitterService.sendAllDone(taskId, success, failed, "全部小节生成失败");
        } else {
            if (state != null) {
                state.setStatus(TaskState.STATUS_COMPLETED);
            }
            sseEmitterService.sendAllDone(taskId, success, failed, null);
            if (failed > 0) {
                log.warn("[小节异步生成] 部分小节失败: taskId={}, success={}, failed={}", taskId, success, failed);
            }
        }
        sseEmitterService.close(taskId);
        log.info("[小节异步生成] 任务完成: taskId={}, success={}, failed={}", taskId, success, failed);
    }

    /**
     * 生成单个小节：复用现有同步 generateSectionContent 逻辑
     */
    private void generateOne(String taskId, Integer chapterId, Section section) {
        String operationId = null;
        try {
            TaskState state = tasks.get(taskId);
            Integer userId = state != null ? state.getUserId() : null;
            // 异步线程无 Spring AOP 上下文，显式建立 token 统计上下文（bizKey=sectionId）
            operationId = TokenUsageContext.begin(userId, AiTokenUsage.BizType.IMMERSIVE_COURSE,
                    null, String.valueOf(section.getId()));

            Section generated = courseGenerationService.generateSectionContent(chapterId, section.getId());

            // 取出本小节消耗的 token，附件到 Section 上随 SSE 推送
            TokenUsageContext.TokenAccum accum = TokenUsageContext.takeTokens(operationId);
            if (accum != null) {
                generated.setTokenStats(String.format("{\"input\":%d,\"output\":%d,\"total\":%d,\"calls\":%d}",
                        accum.getInput(), accum.getOutput(), accum.getTotal(), accum.getCalls()));
            }

            if (state != null) {
                state.getSucceeded().incrementAndGet();
                state.addCompleted(generated);
            }
            sseEmitterService.sendSectionDone(taskId, generated);
            log.info("[小节异步生成] 小节完成: taskId={}, sectionId={}, token: {}", taskId, section.getId(),
                    accum == null ? 0 : accum.getTotal());
        } catch (Exception e) {
            TaskState state = tasks.get(taskId);
            if (state != null) {
                state.getFailed().incrementAndGet();
            }
            log.error("[小节异步生成] 小节失败: taskId={}, sectionId={}, name={}",
                    taskId, section.getId(), section.getSectionName(), e);
            sseEmitterService.sendSectionFailed(taskId, section.getId(),
                    section.getSectionName(), e.getMessage());
        } finally {
            TokenUsageContext.clear();
        }
    }

    /**
     * 一次性退还积分（带幂等标记，避免重复退还）
     */
    private void refundOnce(TaskState state, String reason) {
        if (state == null || !state.markRefunded()) {
            return;
        }
        try {
            memberPointsService.refundPoints(state.getUserId(), POINTS_PER_TASK, BIZ_TYPE, reason);
            log.info("[小节异步生成] 积分已退还: taskId={}, userId={}, reason={}",
                    state.getTaskId(), state.getUserId(), reason);
        } catch (Exception e) {
            log.error("[小节异步生成] 积分退还失败: taskId={}, userId={}",
                    state.getTaskId(), state.getUserId(), e);
        }
    }

    /**
     * 查询任务状态（SSE 连接建立时用于补发已完成小节）
     */
    public TaskState getTaskState(String taskId) {
        return tasks.get(taskId);
    }

    /**
     * 构建 SSE 快照 DTO：只暴露前端需要的字段，避免序列化内部计数器
     */
    public TaskSnapshot buildSnapshot(String taskId) {
        TaskState state = tasks.get(taskId);
        if (state == null) {
            return null;
        }
        return new TaskSnapshot(state.getTaskId(), state.getStatus(), state.getTotal(),
                state.getSucceeded().get(), state.getFailed().get(), state.snapshotCompleted());
    }

    // ======================== SSE 快照 DTO ========================

    @Data
    public static class TaskSnapshot {
        private final String taskId;
        private final String status;
        private final int total;
        private final int succeeded;
        private final int failed;
        private final List<Section> completedSections;

        public TaskSnapshot(String taskId, String status, int total, int succeeded, int failed,
                            List<Section> completedSections) {
            this.taskId = taskId;
            this.status = status;
            this.total = total;
            this.succeeded = succeeded;
            this.failed = failed;
            this.completedSections = completedSections;
        }
    }

    // ======================== 内部状态类 ========================

    @Data
    public static class TaskState {
        static final String STATUS_RUNNING = "RUNNING";
        static final String STATUS_COMPLETED = "COMPLETED";
        static final String STATUS_FAILED = "FAILED";

        private final String taskId;
        private final Integer chapterId;
        private final Integer userId;
        private final int total;
        private volatile String status = STATUS_RUNNING;

        private final AtomicInteger succeeded = new AtomicInteger(0);
        private final AtomicInteger failed = new AtomicInteger(0);
        private volatile boolean refunded = false;

        /** 已完成小节列表，用于 SSE 断线重连补发 */
        private final List<Section> completedSections = new ArrayList<>();

        public TaskState(String taskId, Integer chapterId, Integer userId, int total) {
            this.taskId = taskId;
            this.chapterId = chapterId;
            this.userId = userId;
            this.total = total;
        }

        public boolean markRefunded() {
            synchronized (this) {
                if (refunded) {
                    return false;
                }
                refunded = true;
                return true;
            }
        }

        public void addCompleted(Section section) {
            synchronized (completedSections) {
                completedSections.add(section);
            }
        }

        public List<Section> snapshotCompleted() {
            synchronized (completedSections) {
                return new ArrayList<>(completedSections);
            }
        }
    }
}
