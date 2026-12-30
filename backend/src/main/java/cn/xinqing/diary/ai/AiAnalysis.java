package cn.xinqing.diary.ai;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * AI 情绪分析实体类
 * 对应数据库 ai_analysis 表
 */
@Getter
@Setter
@TableName("ai_analysis")
public class AiAnalysis {

    // 分析记录主键
    @TableId(type = IdType.AUTO)
    private Long id;

    // 关联的日记ID
    private Long diaryId;

    // 情绪列表，以JSON字符串存储
    private String emotions;

    // 情绪原因分析
    private String reason;

    // 情绪安慰
    private String comfort;

    // 行动建议，以JSON字符串存储
    private String suggestions;

    // 创建时间
    private LocalDateTime createTime;

    // 更新时间
    private LocalDateTime updateTime;
}
