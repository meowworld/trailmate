package com.trailmate.common.exception;

/**
 * 业务异常：携带业务错误码，由全局异常处理器转换为统一响应。
 */
public class BizException extends RuntimeException {

    private final int code;

    /**
     * 创建指定业务错误码的异常。
     *
     * @param code    业务错误码
     * @param message 可安全返回给客户端的错误说明
     */
    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 创建默认使用 400 错误码的业务异常。
     *
     * @param message 可安全返回给客户端的错误说明
     */
    public BizException(String message) {
        this(400, message);
    }

    public int getCode() {
        return code;
    }
}
