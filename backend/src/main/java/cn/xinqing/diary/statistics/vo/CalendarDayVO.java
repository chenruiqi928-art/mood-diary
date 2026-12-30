package cn.xinqing.diary.statistics.vo;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;

/**
 * 心情日历每日统计结果
 * 用于展示某一天的情绪摘要
 */
@Getter
@Setter
public class CalendarDayVO {

    // 记录日期
    private LocalDate date;

    // 当天记录次数
    private Long recordCount;

    // 当天平均心情评分
    private BigDecimal averageScore;

    // 当天代表心情
    private String moodType;
}
