package cn.xinqing.diary.record.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 日记保存请求对象
 * 用于新增日记和编辑日记
 */
@Getter
@Setter
public class DiarySaveDTO {

    // 日记标题，允许为空
    @Size(max = 100, message = "标题不能超过100个字符")
    private String title;

    // 日记正文，根据记录类型进行校验
    private String content;

    // 心情类型
    @NotBlank(message = "请选择心情")
    @Pattern(
        regexp = "开心|平静|兴奋|难过|焦虑|生气|疲惫|迷茫",
        message = "心情类型不正确"
    )
    private String moodType;

    // 心情评分，只允许1到10的整数
    @NotNull(message = "请填写心情评分")
    @Min(value = 1, message = "心情评分不能小于1")
    @Max(value = 10, message = "心情评分不能大于10")
    @Digits(integer = 2, fraction = 0, message = "心情评分必须为整数")
    private BigDecimal moodScore;

    // 记录类型：0快速记录，1完整日记
    @NotNull(message = "请选择记录类型")
    @Min(value = 0, message = "记录类型不正确")
    @Max(value = 1, message = "记录类型不正确")
    @Digits(integer = 1, fraction = 0, message = "记录类型必须为整数")
    private BigDecimal recordType;

    // 影响因素标签ID集合，允许不选择
    private List<
        @NotNull(message = "标签ID不能为空")
        @Positive(message = "标签ID必须为正数")
        Long
    > tagIds;

    /**
     * 校验正文与记录类型是否匹配
     */
    @AssertTrue(message = "快速记录不能填写正文，完整日记正文须为1到5000个字符")
    public boolean isContentValid() {

        // 记录类型为空时由 @NotNull 处理
        if (recordType == null) {
            return true;
        }

        // 快速记录允许不填写正文
        if (recordType.compareTo(BigDecimal.ZERO) == 0) {
            return content == null || content.isBlank();
        }

        // 完整日记必须填写正文
        if (recordType.compareTo(BigDecimal.ONE) == 0) {

            if (content == null) {
                return false;
            }

            String text = content.strip();

            return !text.isEmpty() && text.length() <= 5000;
        }

        // 非法记录类型由其他注解处理
        return true;
    }
}