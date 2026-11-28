package com.trailmate.ai.tool;

import com.trailmate.ai.dto.tool.LeaderToolCall;

import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * 单次 AI 请求内的只读工具调用记录器。
 *
 * <p>工具执行与 SSE 输出可能在不同线程，使用并发队列传递调用摘要；
 * 这里只记录工具名、展示标签与成功标记，不记录查询结果或用户数据。</p>
 */
public class LeaderToolCallRecorder {

    private final Queue<LeaderToolCall> calls = new ConcurrentLinkedQueue<>();

    /**
     * 记录一次工具调用。
     *
     * @param name  工具名
     * @param label 前端展示标签
     * @param ok    是否成功返回
     */
    public void record(String name, String label, boolean ok) {
        calls.add(new LeaderToolCall(name, label, ok));
    }

    /**
     * 取出并清空尚未消费的调用记录。
     *
     * @return 按发生顺序排列的调用摘要
     */
    public List<LeaderToolCall> drain() {
        List<LeaderToolCall> drained = new ArrayList<>();
        LeaderToolCall call;
        while ((call = calls.poll()) != null) {
            drained.add(call);
        }
        return drained;
    }
}
