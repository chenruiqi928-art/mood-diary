package cn.xinqing.diary.record.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 日记与标签的联合查询结果
 * 用于批量查询日记关联的标签信息
 */
@Getter
@Setter
public class DiaryTagVO {

    // 日记ID
    private Long diaryId;

    // 标签ID
    private Long tagId;

    // 标签名称
    private String tagName;
}
