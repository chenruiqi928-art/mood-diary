package cn.xinqing.diary.ai.vo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.Setter;

/**
 * 历史情绪周报列表返回对象
 * 仅返回列表展示所需的信息
 */
@Getter
@Setter
public class WeeklyReportListVO {

    // 周报ID
    private Long id;

    // 本周开始日期
    private LocalDate weekStart;

    // 本周结束日期
    private LocalDate weekEnd;

    // 统计截止时间
    private LocalDateTime statisticsEndTime;

    // 记录总次数
    private Long recordCount;

    // 实际记录天数
    private Integer recordDays;

    // 平均心情评分
    private BigDecimal avgScore;

    // AI情绪总结
    private String summary;

    // 最近生成时间
    private LocalDateTime updateTime;
}
