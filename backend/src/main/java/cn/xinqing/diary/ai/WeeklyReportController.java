package cn.xinqing.diary.ai;

import cn.xinqing.diary.ai.vo.WeeklyReportVO;
import cn.xinqing.diary.common.Result;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/**
 * AI情绪周报控制层
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class WeeklyReportController {

    private final WeeklyReportGenerator weeklyReportGenerator;

    /**
     * 生成当前用户的本周情绪报告
     */
    @PostMapping("/weekly")
    public ResponseEntity<Result<WeeklyReportVO>> generateWeeklyReport(
            @AuthenticationPrincipal Jwt jwt
    ) {

        // 从JWT获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 调用周报生成器
        WeeklyReportVO result =
                weeklyReportGenerator.generate(userId);

        // 返回周报结果
        return ResponseEntity.ok(Result.success(result));
    }

    /**
     * 处理记录天数不足、重复生成等业务异常
     */
    @ExceptionHandler(AiAnalysisException.class)
    public ResponseEntity<Result<Void>> handleAiException(
            AiAnalysisException e
    ) {

        return ResponseEntity.status(e.getCode())
                .body(Result.error(
                        e.getCode(),
                        e.getMessage()
                ));
    }

    /**
     * 处理模型调用和JSON解析异常
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Result<Void>> handleAiServiceException(
            IllegalStateException e
    ) {

        return ResponseEntity.status(500)
                .body(Result.error(
                        500,
                        "AI周报生成失败，请稍后重试"
                ));
    }
}