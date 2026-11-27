package com.trailmate.common.api;

/**
 * 统一响应结构：code 为 0 表示成功，非 0 表示业务错误码。
 */
public record Result<T>(Integer code, String message, T data) {

    /**
     * 构造携带业务数据的成功响应。
     *
     * @param data 响应数据
     * @param <T>  数据类型
     * @return {@code code=0} 的成功响应
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(0, "success", data);
    }

    /**
     * 构造无响应数据的成功结果。
     *
     * @return {@code data=null} 的成功响应
     */
    public static Result<Void> success() {
        return new Result<>(0, "success", null);
    }

    /**
     * 构造统一业务失败响应。
     *
     * @param code    稳定业务错误码
     * @param message 面向调用方的错误说明
     * @param <T>     响应数据类型
     * @return 不携带业务数据的失败响应
     */
    public static <T> Result<T> fail(Integer code, String message) {
        return new Result<>(code, message, null);
    }
}
