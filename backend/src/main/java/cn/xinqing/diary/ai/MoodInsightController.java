package cn.xinqing.diary.ai;

import cn.xinqing.diary.ai.vo.MoodInsightVO;
import cn.xinqing.diary.common.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI情绪规律洞察控制层
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class MoodInsightController {

    private final MoodInsightGenerator moodInsightGenerator;

    /**
     * 生成当前登录用户近30天的情绪规律洞察
     */
    @PostMapping("/insight")
    public ResponseEntity<Result<MoodInsightVO>> generateInsight(
            @AuthenticationPrincipal Jwt jwt) {

        // 从登录凭证中获取用户ID，防止跨用户访问
        Long userId = Long.valueOf(jwt.getSubject());

        // 调用AI情绪规律洞察生成器
        MoodInsightVO result =
                moodInsightGenerator.generate(userId);

        return ResponseEntity.ok(Result.success(result));
    }

    /**
     * 处理记录天数不足、重复生成等业务异常
     */
    @ExceptionHandler(AiAnalysisException.class)
    public ResponseEntity<Result<Void>> handleAiException(
            AiAnalysisException e) {

        return ResponseEntity.status(e.getCode())
                .body(Result.error(
                        e.getCode(),
                        e.getMessage()
                ));
    }

    /**
     * 处理模型调用失败和JSON解析异常
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Result<Void>> handleAiServiceException(
            IllegalStateException e) {

        return ResponseEntity.status(500)
                .body(Result.error(
                        500,
                        "AI情绪洞察生成失败，请稍后重试"
                ));
    }
}