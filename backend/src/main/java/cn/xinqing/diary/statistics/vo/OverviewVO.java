package cn.xinqing.diary.statistics.vo;

import java.math.BigDecimal;
import java.util.List;

import cn.xinqing.diary.record.vo.DiaryListVO;

import lombok.Getter;
import lombok.Setter;

/**
 * 首页统计概览返回对象
 */
@Getter
@Setter
public class OverviewVO {

    // 当前用户累计记录次数
    private Long totalCount;

    // 本月平均心情评分
    private BigDecimal monthAverage;

    // 最近5条日记
    private List<DiaryListVO> recentDiaries;
}
