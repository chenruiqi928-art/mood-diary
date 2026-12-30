package cn.xinqing.diary.user.dto;

import java.util.HashMap;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonAnySetter;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/**
 * 修改用户昵称请求参数
 */
@Getter
@Setter
public class UpdateNicknameDTO {

    // 昵称不能为空，最多20个字符
    @NotBlank(message = "昵称不能为空")
    @Size(max = 20, message = "昵称不能超过20个字符")
    private String nickname;

    // 收集请求中未定义的额外字段
    @JsonAnySetter
    @Size(max = 0, message = "仅允许修改昵称")
    private final Map<String, Object> extraFields = new HashMap<>();
}
