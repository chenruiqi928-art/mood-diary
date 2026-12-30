package cn.xinqing.diary.record.vo;

import java.time.LocalDateTime;
import java.util.List;

import cn.xinqing.diary.tag.TagVO;

import lombok.Getter;
import lombok.Setter;

/**
 * 日记列表返回对象
 * 仅返回列表页面需要展示的信息
 */
@Getter
@Setter
public class DiaryListVO {

    // 日记ID
    private Long id;

    // 日记标题
    private String title;

    // 日记正文摘要
    private String contentPreview;

    // 心情类型
    private String moodType;

    // 心情评分
    private Integer moodScore;

    // 记录类型：0快速记录，1完整日记
    private Integer recordType;

    // 心情记录时间
    private LocalDateTime recordTime;

    // 影响因素标签
    private List<TagVO> tags;

    // 是否已有AI分析结果
    private Boolean analyzed;

    // 当前日记是否已收藏
    private Boolean favorite;
}
