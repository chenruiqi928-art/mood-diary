package cn.xinqing.diary.ai.vo;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * AI情绪规律洞察返回对象
 */
@Getter
@Setter
public class MoodInsightVO {

    // 整体情绪总结
    private String summary;

    // 发现的情绪规律
    private List<String> patterns;

    // 个性化行动建议
    private List<String> suggestions;
}