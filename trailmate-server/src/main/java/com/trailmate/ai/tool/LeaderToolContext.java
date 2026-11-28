package com.trailmate.ai.tool;

/**
 * 工具上下文键：由服务端在发起模型调用时写入，不暴露在工具参数 schema 中。
 *
 * <p>模型只能看到工具的名称、描述和普通参数；登录用户与调用记录器仅由服务端注入，
 * 因此模型无法指定或伪造其他用户。</p>
 */
public final class LeaderToolContext {

    public static final String USER_ID = "trailmate.userId";
    public static final String RECORDER = "trailmate.toolRecorder";

    /**
     * 上下文键常量类禁止实例化。
     */
    private LeaderToolContext() {
    }
}
