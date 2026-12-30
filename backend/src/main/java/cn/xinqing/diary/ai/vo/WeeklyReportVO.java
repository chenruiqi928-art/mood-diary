package cn.xinqing.diary.ai.vo;

import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * AI情绪周报返回对象
 */
@Getter
@Setter
public class WeeklyReportVO {

    // 本周情绪总结
    private String summary;

    // 下周行动建议
    private List<String> suggestions;
}
