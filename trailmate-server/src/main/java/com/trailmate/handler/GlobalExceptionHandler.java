package com.trailmate.handler;

import cn.dev33.satoken.exception.NotLoginException;
import com.trailmate.common.api.ErrorCodes;
import com.trailmate.common.api.Result;
import com.trailmate.common.exception.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 全局异常处理：保持稳定的错误响应结构。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 将可预期业务异常转换为统一响应，并保留异常中的业务错误码。
     */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBizException(BizException ex) {
        return Result.fail(ex.getCode(), ex.getMessage());
    }

    /**
     * 将 SaToken 未登录异常映射为 HTTP 401 和统一错误体。
     */
    @ExceptionHandler(NotLoginException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public Result<Void> handleNotLoginException(NotLoginException ex) {
        return Result.fail(ErrorCodes.UNAUTHORIZED, "未登录或登录已过期");
    }

    /**
     * 汇总 Bean Validation 字段错误，返回可定位到字段的 HTTP 400 响应。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleValidationException(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return Result.fail(ErrorCodes.BAD_REQUEST, message);
    }

    /**
     * 处理 JSON 结构错误、类型不匹配等不可读取请求体，避免暴露反序列化细节。
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleUnreadableMessage(HttpMessageNotReadableException ex) {
        log.warn("请求体解析失败：{}", ex.getMessage());
        return Result.fail(ErrorCodes.BAD_REQUEST, "请求参数格式不正确");
    }

    /**
     * 记录未处理异常堆栈并返回通用 HTTP 500 文案，避免泄露内部实现。
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleException(Exception ex) {
        log.error("未处理异常", ex);
        return Result.fail(ErrorCodes.INTERNAL_ERROR, "系统繁忙，请稍后重试");
    }
}
