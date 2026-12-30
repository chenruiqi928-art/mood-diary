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

import cn.xinqing.diary.common.PageVO;
import cn.xinqing.diary.record.dto.DiaryQueryDTO;
import cn.xinqing.diary.record.vo.DiaryListVO;

import cn.xinqing.diary.record.vo.DiaryDetailVO;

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
        /**
     * 分页查询当前用户的日记列表
     */
    @GetMapping
    public ResponseEntity<Result<PageVO<DiaryListVO>>> getDiaryPage(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @ModelAttribute DiaryQueryDTO query) {

        // 1. 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 2. 调用分页查询业务
        PageVO<DiaryListVO> result =
                diaryService.getDiaryPage(userId, query);

        // 3. 返回查询结果
        return ResponseEntity.ok(
                Result.success(result)
        );
    }


        /**
         * 根据日记ID查询日记详情
         */
        @GetMapping("/{id}")
        public ResponseEntity<Result<DiaryDetailVO>> getDiaryDetail(
                @AuthenticationPrincipal Jwt jwt,
                @PathVariable("id") Long diaryId) {

        // 1. 从JWT中获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 2. 调用日记详情查询业务
        Optional<DiaryDetailVO> result =
                diaryService.getDiaryDetail(userId, diaryId);

        // 3. 日记不存在或无权访问时统一返回404
        if (result.isEmpty()) {
                return ResponseEntity.status(404)
                        .body(Result.error(404, "日记不存在"));
        }

        // 4. 返回日记详情
        return ResponseEntity.ok(
                Result.success(result.get())
        );
        }

        /**
         * 编辑当前用户的日记
         */
        @PutMapping("/{id}")
        public ResponseEntity<Result<Void>> updateDiary(
                @AuthenticationPrincipal Jwt jwt,
                @PathVariable("id") Long diaryId,
                @Valid @RequestBody DiarySaveDTO dto) {

        // 1. 从JWT中获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 2. 调用编辑日记业务
        DiaryService.UpdateResult result =
                diaryService.updateDiary(
                        userId,
                        diaryId,
                        dto
                );

        // 3. 根据业务处理结果返回对应响应
        return switch (result) {

                // 编辑成功
                case SUCCESS ->
                        ResponseEntity.ok(
                                Result.success()
                        );

                // 日记不存在或无权访问
                case NOT_FOUND ->
                        ResponseEntity.status(404)
                                .body(Result.error(
                                        404,
                                        "日记不存在"
                                ));

                // 标签不存在
                case INVALID_TAG ->
                        ResponseEntity.badRequest()
                                .body(Result.error(
                                        400,
                                        "存在无效的影响因素标签"
                                ));

                // 禁止将完整日记降级为快速记录
                case INVALID_TYPE ->
                        ResponseEntity.badRequest()
                                .body(Result.error(
                                        400,
                                        "完整日记不能修改为快速记录"
                                ));
        };
        }




        /**
         * 删除指定日记
         */
        @DeleteMapping("/{id}")
        public ResponseEntity<Result<Void>> deleteDiary(
                @AuthenticationPrincipal Jwt jwt,
                @PathVariable("id") Long diaryId) {

        // 1. 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 2. 调用删除业务
        boolean success = diaryService.deleteDiary(
                userId,
                diaryId
        );

        // 3. 日记不存在或无权删除
        if (!success) {
                return ResponseEntity.status(404)
                        .body(Result.error(
                                404,
                                "日记不存在"
                        ));
        }

        // 4. 返回删除成功
        return ResponseEntity.ok(
                Result.success()
        );
        }

        /**
         * 收藏或取消收藏日记
         */
        @PutMapping("/{id}/favorite")
        public ResponseEntity<Result<Void>> updateFavorite(
                @AuthenticationPrincipal Jwt jwt,
                @PathVariable("id") Long diaryId,
                @RequestParam("favorite") boolean favorite) {

        // 1. 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 2. 调用收藏业务
        boolean success = diaryService.updateFavorite(
                userId,
                diaryId,
                favorite
        );

        // 3. 日记不存在或无权操作
        if (!success) {
                return ResponseEntity.status(404)
                        .body(Result.error(
                                404,
                                "日记不存在"
                        ));
        }

        // 4. 返回操作成功
        return ResponseEntity.ok(
                Result.success()
        );
        }

}