package cn.xinqing.diary.ai;

import lombok.Getter;

/**
 * AI分析业务异常
 */
@Getter
public class AiAnalysisException extends RuntimeException {

    // HTTP状态码
    private final int code;

    public AiAnalysisException(int code, String message) {
        super(message);
        this.code = code;
    }
}