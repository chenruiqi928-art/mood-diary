package cn.xinqing.diary.record;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 日记实体类
 * 快速心情记录与完整日记共用 diary 表
 */
@Getter
@Setter
@TableName("diary")
public class Diary {

    // 日记主键，自增
    @TableId(type = IdType.AUTO)
    private Long id;

    // 所属用户ID
    private Long userId;

    // 日记标题，可为空
    private String title;

    // 日记正文，快速记录时为空
    private String content;

    // 心情类型
    private String moodType;

    // 心情评分，范围1到10
    private Integer moodScore;

    // 记录类型：0快速记录，1完整日记
    private Integer recordType;

    // 是否收藏：0未收藏，1已收藏
    private Integer isFavorite;

    // 心情记录时间，补写正文时保持不变
    private LocalDateTime recordTime;

    // 创建时间
    private LocalDateTime createTime;

    // 更新时间
    private LocalDateTime updateTime;
}
