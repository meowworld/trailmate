package com.trailmate.common.api;

/**
 * 稳定业务错误码，与统一响应中的 code 对应。
 */
public final class ErrorCodes {

    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;
    public static final int CONFLICT = 409;
    public static final int INTERNAL_ERROR = 500;

    /**
     * 错误码常量类禁止实例化。
     */
    private ErrorCodes() {
    }
}
