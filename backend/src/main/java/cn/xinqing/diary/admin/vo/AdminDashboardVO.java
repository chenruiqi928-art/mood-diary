package cn.xinqing.diary.admin.vo;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理员后台统计概览
 * 仅返回系统汇总数据
 */
@Getter
@Setter
public class AdminDashboardVO {

    // 普通用户总数
    private Long userCount;

    // 心情记录总数
    private Long diaryCount;
}
