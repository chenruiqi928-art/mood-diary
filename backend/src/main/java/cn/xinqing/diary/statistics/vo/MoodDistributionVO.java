package cn.xinqing.diary.statistics.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 心情分布统计返回对象
 * 用于前端绘制心情分布环形图
 */
@Getter
@Setter
public class MoodDistributionVO {

    // 心情类型
    private String moodType;

    // 该心情出现的次数
    private Long recordCount;
}
