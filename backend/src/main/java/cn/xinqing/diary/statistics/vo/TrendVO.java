package cn.xinqing.diary.statistics.vo;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;

/**
 * 情绪趋势每日统计结果
 */
@Getter
@Setter
public class TrendVO {

    // 统计日期
    private LocalDate date;

    // 当天平均心情评分
    private BigDecimal averageScore;
}
