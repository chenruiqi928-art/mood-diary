package cn.xinqing.diary.ai;

import cn.xinqing.diary.ai.vo.WeeklyReportVO;
import cn.xinqing.diary.common.Result;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import cn.xinqing.diary.ai.vo.WeeklyReportListVO;
import cn.xinqing.diary.common.PageVO;
import cn.xinqing.diary.ai.vo.WeeklyReportDetailVO;

/**
 * AI情绪周报控制层
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class WeeklyReportController {

        private final WeeklyReportGenerator weeklyReportGenerator;
        private final WeeklyReportService weeklyReportService;

        /**
         * 获取当前登录用户本周已生成的情绪周报
         */
        @GetMapping("/weekly")
        public ResponseEntity<Result<WeeklyReportVO>> getWeeklyReport(
                        @AuthenticationPrincipal Jwt jwt) {

                // 从登录凭证中获取当前用户ID
                Long userId = Long.valueOf(jwt.getSubject());

                // 查询数据库中已有的周报
                WeeklyReportVO report = weeklyReportService.getCurrentWeeklyReport(userId);

                return ResponseEntity.ok(Result.success(report));
        }

        /**
         * 生成当前用户的本周情绪报告
         */
        @PostMapping("/weekly")
        public ResponseEntity<Result<WeeklyReportVO>> generateWeeklyReport(
                        @AuthenticationPrincipal Jwt jwt) {

                // 从JWT获取当前登录用户ID
                Long userId = Long.valueOf(jwt.getSubject());

                // 调用周报生成器
                WeeklyReportVO result = weeklyReportGenerator.generate(userId);

                // 返回周报结果
                return ResponseEntity.ok(Result.success(result));
        }
        /**
         * 分页获取当前用户的历史情绪周报
         */
        @GetMapping("/history")
        public ResponseEntity<Result<PageVO<WeeklyReportListVO>>> getHistoryPage(
                @AuthenticationPrincipal Jwt jwt,
                @RequestParam(defaultValue = "1") int page,
                @RequestParam(defaultValue = "5") int pageSize
        ) {

        // 从JWT中获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 分页查询本人周报
        PageVO<WeeklyReportListVO> result =
                weeklyReportService.getHistoryPage(
                        userId,
                        page,
                        pageSize
                );

        return ResponseEntity.ok(Result.success(result));
        }

        /**
         * 获取指定周报详情
         */
        @GetMapping("/{id}")
        public ResponseEntity<Result<WeeklyReportDetailVO>> getReportDetail(
                @AuthenticationPrincipal Jwt jwt,
                @PathVariable("id") Long id
        ) {

        // 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 查询本人周报详情
        WeeklyReportDetailVO result =
                weeklyReportService.getReportDetail(userId, id);

        return ResponseEntity.ok(Result.success(result));
        }

        /**
         * 删除指定周报
         */
        @DeleteMapping("/{id}")
        public ResponseEntity<Result<Void>> deleteReport(
                @AuthenticationPrincipal Jwt jwt,
                @PathVariable("id") Long id
        ) {

        // 获取当前登录用户ID
        Long userId = Long.valueOf(jwt.getSubject());

        // 删除本人周报
        weeklyReportService.deleteReport(userId, id);

        return ResponseEntity.ok(Result.success());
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
                                                e.getMessage()));
        }

        /**
         * 处理模型调用和JSON解析异常
         */
        @ExceptionHandler(IllegalStateException.class)
        public ResponseEntity<Result<Void>> handleAiServiceException(
                        IllegalStateException e) {

                return ResponseEntity.status(500)
                                .body(Result.error(
                                                500,
                                                "AI周报生成失败，请稍后重试"));
        }
}