package cn.xinqing.diary.record.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * 日记列表查询参数
 * 支持分页、关键词、日期和心情筛选
 */
@Getter
@Setter
public class DiaryQueryDTO {

    // 当前页码，默认第一页
    @NotNull(message = "页码不能为空")
    @Min(value = 1, message = "页码不能小于1")
    private Integer page = 1;

    // 每页记录数量，默认10条
    @NotNull(message = "每页数量不能为空")
    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 100, message = "每页数量不能超过100")
    private Integer pageSize = 10;

    // 搜索关键词
    @Size(max = 100, message = "搜索关键词不能超过100个字符")
    private String keyword;

    // 按日期筛选
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    // 按心情类型筛选
    @Pattern(
        regexp = "开心|平静|兴奋|难过|焦虑|生气|疲惫|迷茫",
        message = "心情类型不正确"
    )
    private String moodType;

    // 是否只查询已收藏的日记
    private Boolean favoriteOnly;
}