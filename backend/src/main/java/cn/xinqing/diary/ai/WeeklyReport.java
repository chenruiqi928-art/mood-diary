package cn.xinqing.diary.ai;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;



/**
 * AI 情绪周报实体类
 * 对应数据库 weekly_report 表
 */
@Getter
@Setter
@TableName("weekly_report")
public class WeeklyReport {

    // 周报主键
    @TableId(type = IdType.AUTO)
    private Long id;

    // 所属用户ID
    private Long userId;

    // 本周开始日期（周一）
    private LocalDate weekStart;

    // 本周结束日期（周日）
    private LocalDate weekEnd;

    // 生成周报时的统计截止时间
    private LocalDateTime statisticsEndTime;

    // 本周记录总次数
    private Long recordCount;

    // 本周实际记录天数
    private Integer recordDays;

    // 本周平均心情评分
    private BigDecimal avgScore;

    // AI生成的情绪总结
    private String summary;

    // 行动建议，以JSON字符串存储
    private String suggestions;

    // 创建时间
    private LocalDateTime createTime;

    // 更新时间
    private LocalDateTime updateTime;
}