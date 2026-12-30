package cn.xinqing.diary.ai.vo;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * 历史周报详情返回对象
 * 继承列表已有字段，补充行动建议和创建时间
 */
@Getter
@Setter
public class WeeklyReportDetailVO extends WeeklyReportListVO {

    // AI生成的行动建议
    private List<String> suggestions;

    // 首次生成时间
    private LocalDateTime createTime;
}
