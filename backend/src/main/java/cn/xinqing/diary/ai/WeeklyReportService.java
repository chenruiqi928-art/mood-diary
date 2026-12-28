package cn.xinqing.diary.ai;

import cn.xinqing.diary.statistics.StatisticsMapper;
import cn.xinqing.diary.statistics.vo.WeeklyStatisticsVO;
import cn.xinqing.diary.statistics.vo.MoodDistributionVO;
import cn.xinqing.diary.statistics.vo.FactorStatisticsVO;
import cn.xinqing.diary.statistics.vo.TrendVO;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

/**
 * AI情绪周报业务层
 */
@Service
@RequiredArgsConstructor
public class WeeklyReportService {

    private final StatisticsMapper statisticsMapper;

    // 统一使用东八区时间
    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

    // 生成周报所需的最少记录天数
    private static final int MIN_RECORD_DAYS = 3;

    /**
     * 封装周报所需的统计数据
     */
    public record WeeklyData(
            WeeklyStatisticsVO statistics,
            List<TrendVO> trend,
            List<MoodDistributionVO> distribution,
            List<FactorStatisticsVO> factors
    ) {
    }

    /**
     * 获取本周情绪统计数据
     */
    @Transactional(readOnly = true)
    public WeeklyData getWeeklyData(Long userId) {

        // 获取当前时间
        LocalDateTime now = LocalDateTime.now(ZONE_ID);

        // 计算本周一零点
        LocalDateTime startTime = now.toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay();

        // 查询本周总体统计
        WeeklyStatisticsVO statistics =
                statisticsMapper.selectWeeklyStatistics(
                        userId,
                        startTime,
                        now
                );

        // 校验实际记录天数
        if (statistics.getRecordDays() < MIN_RECORD_DAYS) {
            throw new AiAnalysisException(
                    400,
                    "本周至少需要记录3天才能生成情绪周报"
            );
        }

        // 周平均评分保留一位小数
        statistics.setAverageScore(
                statistics.getAverageScore()
                        .setScale(1, RoundingMode.HALF_UP)
        );

        // 查询本周每日情绪趋势
        List<TrendVO> trend =
                statisticsMapper.selectTrend(
                        userId,
                        startTime,
                        now
                );

        for (TrendVO item : trend) {
            item.setAverageScore(
                    item.getAverageScore()
                            .setScale(1, RoundingMode.HALF_UP)
            );
        }

        // 查询本周心情分布
        List<MoodDistributionVO> distribution =
                statisticsMapper.selectMoodDistribution(
                        userId,
                        startTime,
                        now
                );

        // 查询本周影响因素
        List<FactorStatisticsVO> factors =
                statisticsMapper.selectFactorStatistics(
                        userId,
                        startTime,
                        now
                );

        for (FactorStatisticsVO item : factors) {
            item.setAverageScore(
                    item.getAverageScore()
                            .setScale(1, RoundingMode.HALF_UP)
            );
        }

        // 返回汇总数据
        return new WeeklyData(
                statistics,
                trend,
                distribution,
                factors
        );
    }
}