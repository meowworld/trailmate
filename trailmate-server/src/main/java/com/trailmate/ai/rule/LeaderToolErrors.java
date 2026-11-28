package com.trailmate.ai.rule;

/**
 * 只读工具返回给模型的安全错误码；不包含异常堆栈、SQL 或供应商细节。
 */
public final class LeaderToolErrors {

    public static final String UNAUTHORIZED = "UNAUTHORIZED";
    public static final String INVALID_SCENE_CODE = "INVALID_SCENE_CODE";
    public static final String SCENE_NOT_FOUND = "SCENE_NOT_FOUND";
    public static final String QUERY_FAILED = "QUERY_FAILED";

    /**
     * 错误码常量类禁止实例化。
     */
    private LeaderToolErrors() {
    }
}
