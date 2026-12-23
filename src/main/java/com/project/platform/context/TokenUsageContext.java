package com.project.platform.context;

import com.project.platform.entity.AiTokenUsage;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Token 统计上下文
 * <p>
 * 在业务方法（标注 @TrackAiUsage）进入时建立，携带本次操作的业务信息；
 * 模型监听器在响应时读取上下文，把 token 消耗关联到正确的用户 / 场景 / 会话。
 * </p>
 * <p>
 * 使用 InheritableThreadLocal：同步调用在同一线程触发监听器；子线程也能继承上下文。
 * 异步线程池场景（小节生成）由业务代码显式调用 begin 并建立上下文。
 * </p>
 */
public final class TokenUsageContext {

    private static final InheritableThreadLocal<Context> HOLDER = new InheritableThreadLocal<>();

    /** 操作级 token 汇总：operationId -> 累计 token（供流末尾哨兵 / SSE 读取） */
    private static final ConcurrentMap<String, TokenAccum> ACCUMS = new ConcurrentHashMap<>();

    private TokenUsageContext() {
    }

    /** 开始一次业务操作，返回 operationId */
    public static String begin(Integer userId, AiTokenUsage.BizType bizType, String sessionId) {
        return begin(userId, bizType, sessionId, null);
    }

    /** 开始一次业务操作（含业务细键，如小节ID） */
    public static String begin(Integer userId, AiTokenUsage.BizType bizType, String sessionId, String bizKey) {
        String operationId = UUID.randomUUID().toString().replace("-", "");
        Context ctx = new Context();
        ctx.operationId = operationId;
        ctx.userId = userId;
        ctx.bizType = bizType == null ? null : bizType.name();
        ctx.sessionId = sessionId;
        ctx.bizKey = bizKey;
        HOLDER.set(ctx);
        return operationId;
    }

    /** 用指定 operationId 建立上下文（异步场景跨线程复用） */
    public static void beginWithOperationId(String operationId, Integer userId,
                                            AiTokenUsage.BizType bizType, String sessionId, String bizKey) {
        Context ctx = new Context();
        ctx.operationId = operationId;
        ctx.userId = userId;
        ctx.bizType = bizType == null ? null : bizType.name();
        ctx.sessionId = sessionId;
        ctx.bizKey = bizKey;
        HOLDER.set(ctx);
    }

    public static boolean isPresent() {
        return HOLDER.get() != null;
    }

    public static String getOperationId() {
        Context ctx = HOLDER.get();
        return ctx == null ? null : ctx.operationId;
    }

    public static Integer getUserId() {
        Context ctx = HOLDER.get();
        return ctx == null ? null : ctx.userId;
    }

    public static String getBizType() {
        Context ctx = HOLDER.get();
        return ctx == null ? null : ctx.bizType;
    }

    public static String getSessionId() {
        Context ctx = HOLDER.get();
        return ctx == null ? null : ctx.sessionId;
    }

    public static String getBizKey() {
        Context ctx = HOLDER.get();
        return ctx == null ? null : ctx.bizKey;
    }

    /** 累加某次操作的 token（由监听器调用） */
    public static void addTokens(String operationId, int input, int output, int total) {
        if (operationId == null) return;
        ACCUMS.computeIfAbsent(operationId, k -> new TokenAccum()).add(input, output, total);
    }

    /** 取出并移除某次操作的 token 汇总（流末尾哨兵 / SSE 读取后清理） */
    public static TokenAccum takeTokens(String operationId) {
        if (operationId == null) return null;
        return ACCUMS.remove(operationId);
    }

    /** 清理上下文 */
    public static void clear() {
        HOLDER.remove();
    }

    private static class Context {
        private String operationId;
        private Integer userId;
        private String bizType;
        private String sessionId;
        private String bizKey;
    }

    /** 操作级 token 汇总值对象 */
    public static class TokenAccum {
        private int input;
        private int output;
        private int total;
        private int calls;

        private synchronized void add(int input, int output, int total) {
            this.input += input;
            this.output += output;
            this.total += total;
            this.calls++;
        }

        public int getInput() { return input; }
        public int getOutput() { return output; }
        public int getTotal() { return total; }
        public int getCalls() { return calls; }
    }
}
