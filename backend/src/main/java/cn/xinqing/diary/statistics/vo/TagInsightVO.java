package cn.xinqing.diary.statistics.vo;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

/**
 * 标签与情绪评分关联统计
 * 用于比较选择和未选择某个标签时的心情差异
 */
@Getter
@Setter
public class TagInsightVO {

    // 标签名称
    private String tagName;

    // 选择该标签的记录次数
    private Long taggedCount;

    // 未选择该标签的记录次数
    private Long untaggedCount;

    // 选择该标签的实际记录天数
    private Long taggedDays;

    // 未选择该标签的实际记录天数
    private Long untaggedDays;

    // 选择该标签的平均评分
    private BigDecimal taggedAverage;

    // 未选择该标签的平均评分
    private BigDecimal untaggedAverage;

    // 两组平均评分差值
    private BigDecimal scoreDifference;
}
