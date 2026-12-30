package cn.xinqing.diary.statistics.vo;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

/**
 * 影响因素统计返回对象
 * 用于前端绘制影响因素柱状图
 */
@Getter
@Setter
public class FactorStatisticsVO {

    // 标签ID
    private Long tagId;

    // 标签名称
    private String tagName;

    // 标签关联的记录次数
    private Long recordCount;

    // 关联记录的平均心情评分
    private BigDecimal averageScore;
}
