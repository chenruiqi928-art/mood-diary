package cn.xinqing.diary.statistics.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 用户连续记录统计结果
 */
@Getter
@Setter
public class RecordStreakVO {

    // 当前连续记录天数
    private int currentStreak;

    // 历史最长连续记录天数
    private int longestStreak;

    // 累计记录天数
    private int totalDays;
}
