package cn.xinqing.diary.ai.vo;

import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * AI情绪分析结果返回对象
 * 用于向前端展示单篇日记的分析结果
 */
@Getter
@Setter
public class AiAnalysisVO {

    // 识别出的情绪，1到3项
    private List<String> emotions;

    // 可能的情绪产生原因
    private String reason;

    // 情绪安慰与支持
    private String comfort;

    // 可执行的行动建议，2到3项
    private List<String> suggestions;
}
