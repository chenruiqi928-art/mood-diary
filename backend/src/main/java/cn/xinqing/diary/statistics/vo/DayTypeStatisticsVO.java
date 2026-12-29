package cn.xinqing.diary.statistics.vo;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 工作日与周末情绪统计结果
 */
@Getter
@Setter
public class DayTypeStatisticsVO {

    // 日期类型：WEEKDAY 工作日，WEEKEND 周末
    private String dayType;

    // 记录总次数
    private Long recordCount;

    // 实际记录天数
    private Integer recordDays;

    // 平均心情评分
    private BigDecimal averageScore;
}