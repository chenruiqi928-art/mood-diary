package cn.xinqing.diary.record;

import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 日记与影响因素标签关联实体类
 * 对应数据库 diary_tag 表
 */
@Getter
@Setter
@TableName("diary_tag")
public class DiaryTag {

    // 日记ID
    private Long diaryId;

    // 标签ID
    private Long tagId;
}
