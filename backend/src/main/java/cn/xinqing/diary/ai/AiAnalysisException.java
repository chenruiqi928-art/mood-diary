package cn.xinqing.diary.ai;

import lombok.Getter;

/**
 * AI分析业务异常
 */
@Getter
public class AiAnalysisException extends RuntimeException {

    // HTTP状态码
    private final int code;

    /** 传递可向用户展示的失败原因，避免把模型原始响应写进接口错误。 */
    public AiAnalysisException(int code, String message) {
        super(message);
        this.code = code;
    }
}
