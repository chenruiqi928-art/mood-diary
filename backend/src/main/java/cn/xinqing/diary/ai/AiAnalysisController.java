package cn.xinqing.diary.ai;

import cn.xinqing.diary.ai.vo.AiAnalysisVO;
import cn.xinqing.diary.common.Result;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

/**
 * AI情绪分析控制层
 */
@RestController
@RequestMapping("/api/diaries")
@RequiredArgsConstructor
public class AiAnalysisController {

    private final AiAnalysisService aiAnalysisService;

    /**
     * 查询已有的AI分析结果
     */
    @GetMapping("/{id}/analysis")
    public ResponseEntity<Result<AiAnalysisVO>> getAnalysis(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") Long diaryId
    ) {

        // 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 查询AI分析结果
        Optional<AiAnalysisVO> result =
                aiAnalysisService.getAnalysis(userId, diaryId);

        // 未找到分析结果
        if (result.isEmpty()) {
            return ResponseEntity.status(404)
                    .body(Result.error(404, "未找到分析结果"));
        }

        // 返回分析结果
        return ResponseEntity.ok(
                Result.success(result.get())
        );
    }



    /**
     * 生成或重新生成AI分析结果
     */
    @PostMapping("/{id}/analysis")
    public ResponseEntity<Result<AiAnalysisVO>> analyze(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("id") Long diaryId
    ) {

        // 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 调用AI分析业务
        AiAnalysisVO result = aiAnalysisService.analyze(
                userId,
                diaryId
        );

        // 返回分析结果
        return ResponseEntity.ok(Result.success(result));
    }




    /**
     * 处理AI业务异常
     */
    @ExceptionHandler(AiAnalysisException.class)
    public ResponseEntity<Result<Void>> handleAiException(
            AiAnalysisException e
    ) {
        return ResponseEntity.status(e.getCode())
                .body(Result.error(e.getCode(), e.getMessage()));
    }

    /**
     * 处理AI调用、解析及结果转换异常
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Result<Void>> handleAiServiceException(
            IllegalStateException e
    ) {
        return ResponseEntity.status(500)
                .body(Result.error(500, "AI分析服务暂时不可用，请稍后重试"));
    }

}