package cn.xinqing.diary.common;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 统一接口响应结果
 */
@Getter
@AllArgsConstructor
public class Result<T> {

    private Integer code;
    private String message;
    private T data;

    // 成功并返回数据
    public static <T> Result<T> success(T data) {
        return new Result<>(200, "操作成功", data);
    }

    // 成功但不返回数据
    public static <T> Result<T> success() {
        return new Result<>(200, "操作成功", null);
    }

    // 操作失败
    public static <T> Result<T> error(Integer code, String message) {
        return new Result<>(code, message, null);
    }
}
