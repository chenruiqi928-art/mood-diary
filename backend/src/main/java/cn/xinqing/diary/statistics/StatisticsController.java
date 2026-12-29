package cn.xinqing.diary.statistics;

import cn.xinqing.diary.common.Result;
import cn.xinqing.diary.statistics.vo.CalendarDayVO;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

import cn.xinqing.diary.statistics.vo.OverviewVO;

import cn.xinqing.diary.statistics.vo.TrendVO;

import cn.xinqing.diary.statistics.vo.MoodDistributionVO;
import cn.xinqing.diary.statistics.vo.FactorStatisticsVO;

import cn.xinqing.diary.statistics.vo.RecordStreakVO;

/**
 * 情绪统计控制层
 */
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
public class StatisticsController {

        private final StatisticsService statisticsService;

        /**
         * 查询指定月份的心情日历
         */
        @GetMapping("/calendar")
        public ResponseEntity<Result<List<CalendarDayVO>>> getCalendar(
                        @AuthenticationPrincipal Jwt jwt,
                        @RequestParam("month") String month) {

                // 从JWT中获取当前登录用户ID
                Long userId = Long.valueOf(jwt.getSubject());

                YearMonth yearMonth;

                try {
                        // 将月份字符串转换为YearMonth对象
                        yearMonth = YearMonth.parse(month);

                } catch (DateTimeParseException e) {

                        return ResponseEntity.badRequest()
                                        .body(Result.error(
                                                        400,
                                                        "月份格式错误，请使用yyyy-MM格式"));
                }

                // 限制查询范围，确保月份边界在数据库支持范围内
                if (yearMonth.getYear() < 1000
                                || yearMonth.getYear() > 9998) {

                        return ResponseEntity.badRequest()
                                        .body(Result.error(400, "月份超出查询范围"));
                }

                // 调用业务层获取心情日历
                List<CalendarDayVO> result = statisticsService.getCalendar(userId, yearMonth);

                // 返回查询结果
                return ResponseEntity.ok(Result.success(result));
        }

        /**
         * 获取首页统计概览
         */
        @GetMapping("/overview")
        public ResponseEntity<Result<OverviewVO>> getOverview(
                        @AuthenticationPrincipal Jwt jwt) {

                // 获取当前登录用户ID
                Long userId = Long.valueOf(jwt.getSubject());

                // 获取首页统计数据
                OverviewVO overview = statisticsService.getOverview(userId);

                return ResponseEntity.ok(Result.success(overview));
        }

        /**
         * 获取最近7天或30天的情绪趋势
         */
        @GetMapping("/trend")
        public ResponseEntity<Result<List<TrendVO>>> getTrend(
                        @AuthenticationPrincipal Jwt jwt,
                        @RequestParam(value = "days", defaultValue = "7") int days) {

                // 限制允许查询的统计天数
                if (!isValidDays(days)) {

                        return ResponseEntity.badRequest()
                                        .body(Result.error(
                                                        400,
                                                        "统计天数只能为7天或30天"));
                }

                // 获取当前登录用户ID
                Long userId = Long.valueOf(jwt.getSubject());

                // 查询情绪趋势
                List<TrendVO> result = statisticsService.getTrend(userId, days);

                return ResponseEntity.ok(Result.success(result));
        }

        /**
         * 判断统计天数是否合法
         */
        private boolean isValidDays(int days) {
                return days == 7 || days == 30;
        }

        /**
         * 获取心情分布统计
         * 用于绘制环形图
         */
        @GetMapping("/distribution")
        public ResponseEntity<Result<List<MoodDistributionVO>>> getMoodDistribution(
                        @AuthenticationPrincipal Jwt jwt,
                        @RequestParam(value = "days", defaultValue = "7") int days) {

                // 校验统计天数
                if (!isValidDays(days)) {

                        return ResponseEntity.badRequest()
                                        .body(Result.error(
                                                        400,
                                                        "统计天数只能为7天或30天"));
                }

                // 获取当前登录用户ID
                Long userId = Long.valueOf(jwt.getSubject());

                // 查询心情分布
                List<MoodDistributionVO> result = statisticsService.getMoodDistribution(userId, days);

                return ResponseEntity.ok(Result.success(result));
        }

        /**
         * 获取影响因素统计
         * 用于绘制柱状图
         */
        @GetMapping("/factors")
        public ResponseEntity<Result<List<FactorStatisticsVO>>> getFactorStatistics(
                        @AuthenticationPrincipal Jwt jwt,
                        @RequestParam(value = "days", defaultValue = "7") int days) {

                // 校验统计天数
                if (!isValidDays(days)) {

                        return ResponseEntity.badRequest()
                                        .body(Result.error(
                                                        400,
                                                        "统计天数只能为7天或30天"));
                }

                // 获取当前登录用户ID
                Long userId = Long.valueOf(jwt.getSubject());

                // 查询影响因素统计
                List<FactorStatisticsVO> result = statisticsService.getFactorStatistics(userId, days);

                return ResponseEntity.ok(Result.success(result));
        }

        /**
         * 获取年度情绪热力图
         *
         * @param jwt  当前用户登录凭证
         * @param year 查询年份
         * @return 年度每日情绪统计
         */
        @GetMapping("/heatmap")
        public ResponseEntity<Result<List<CalendarDayVO>>> getYearlyHeatmap(
                        @AuthenticationPrincipal Jwt jwt,
                        @RequestParam("year") int year) {

                // 从登录凭证获取当前用户ID，防止越权查询
                Long userId = Long.valueOf(jwt.getSubject());

                // 校验年份范围
                if (year < 1000 || year > 9998) {
                        return ResponseEntity.badRequest()
                                        .body(Result.error(
                                                        400,
                                                        "年份超出查询范围"));
                }

                // 调用业务层获取年度热力图数据
                List<CalendarDayVO> result = statisticsService.getYearlyHeatmap(
                                userId,
                                year);

                return ResponseEntity.ok(Result.success(result));
        }

        /**
         * 获取用户连续记录统计
         * 包括当前连续天数、历史最长连续天数和累计记录天数
         */
        @GetMapping("/streak")
        public ResponseEntity<Result<RecordStreakVO>> getRecordStreak(
                        @AuthenticationPrincipal Jwt jwt) {

                // 获取当前登录用户ID
                Long userId = Long.valueOf(jwt.getSubject());

                // 查询用户连续记录统计
                RecordStreakVO result = statisticsService.getRecordStreak(userId);

                return ResponseEntity.ok(Result.success(result));
        }
}