package cn.xinqing.diary.record;

import cn.xinqing.diary.common.Result;
import cn.xinqing.diary.record.dto.DiarySaveDTO;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

/**
 * 日记控制层
 */
@RestController
@RequestMapping("/api/diaries")
@RequiredArgsConstructor
public class DiaryController {

    private final DiaryService diaryService;

    /**
     * 新增快速心情记录或完整日记
     */
    @PostMapping
    public ResponseEntity<Result<Long>> createDiary(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody DiarySaveDTO dto) {

        // 1. 从已经验证的JWT中获取用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 2. 调用新增日记业务
        Optional<Long> diaryId =
                diaryService.createDiary(userId, dto);

        // 3. 处理不存在的标签
        if (diaryId.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Result.error(400, "存在无效的影响因素标签"));
        }

        // 4. 返回新增日记ID
        return ResponseEntity.ok(
                Result.success(diaryId.get())
        );
    }
}