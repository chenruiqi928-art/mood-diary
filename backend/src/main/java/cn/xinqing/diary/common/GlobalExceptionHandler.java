package cn.xinqing.diary.common;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理请求参数校验失败
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidationException(
            MethodArgumentNotValidException e) {

        // 获取第一个校验失败的字段
        FieldError error = e.getBindingResult().getFieldError();

        // 获取 DTO 中定义的错误提示
        String message = error != null
                ? error.getDefaultMessage()
                : "请求参数错误";

        // 返回 HTTP 400
        return ResponseEntity.badRequest()
                .body(Result.error(400, message));
    }
}