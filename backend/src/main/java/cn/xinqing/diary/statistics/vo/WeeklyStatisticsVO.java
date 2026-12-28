package cn.xinqing.diary.statistics.vo;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 本周情绪统计数据
 * 用于生成AI情绪周报
 */
@Getter
@Setter
public class WeeklyStatisticsVO {

    // 本周记录总次数
    private Long recordCount;

    // 本周实际记录天数
    private Long recordDays;

    // 本周平均心情评分
    private BigDecimal averageScore;

    // 本周最高评分
    private Integer maxScore;

    // 本周最低评分
    private Integer minScore;
}
