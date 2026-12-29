package cn.xinqing.diary.ai;

import cn.xinqing.diary.statistics.StatisticsMapper;
import cn.xinqing.diary.statistics.vo.DayTypeStatisticsVO;
import cn.xinqing.diary.statistics.vo.TagInsightVO;
import cn.xinqing.diary.statistics.vo.WeeklyStatisticsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * AI情绪规律洞察统计服务
 * 仅汇总统计数据，不读取日记正文
 */
@Service
@RequiredArgsConstructor
public class MoodInsightService {

    private final StatisticsMapper statisticsMapper;

    // 统一使用东八区时间
    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

    // 生成洞察至少需要5个不同记录日
    private static final int MIN_RECORD_DAYS = 5;

    // 每个比较组至少需要2个不同记录日
    private static final int MIN_GROUP_DAYS = 2;

    /**
     * 获取近30天的情绪洞察统计数据
     */
    @Transactional(readOnly = true)
    public InsightData getInsightData(Long userId) {

        LocalDateTime now = LocalDateTime.now(ZONE_ID);

        // 包含今天在内的近30个自然日
        LocalDateTime startTime = now.toLocalDate()
                .minusDays(29)
                .atStartOfDay();

        // 将30天划分为两个15天区间
        LocalDateTime middleTime = startTime.plusDays(15);

        // 复用已有的区间统计查询
        WeeklyStatisticsVO previous =
                statisticsMapper.selectWeeklyStatistics(
                        userId, startTime, middleTime);

        WeeklyStatisticsVO recent =
                statisticsMapper.selectWeeklyStatistics(
                        userId, middleTime, now);

        // 两个区间没有重叠，可以直接累加记录天数
        long recordDays = previous.getRecordDays()
                + recent.getRecordDays();

        if (recordDays < MIN_RECORD_DAYS) {
            throw new AiAnalysisException(
                    400,
                    "近30天至少记录5天心情，才能生成情绪规律洞察"
            );
        }

        // 比较最近15天与之前15天
        Comparison recentVsPrevious = compare(
                previous.getRecordDays(),
                previous.getAverageScore(),
                recent.getRecordDays(),
                recent.getAverageScore()
        );

        // 比较工作日与周末
        Comparison weekendVsWeekday =
                getDayTypeComparison(userId, startTime, now);

        // 分析不同标签与心情评分的关联
        List<TagInsightVO> tags =
                getTagInsights(userId, startTime, now);

        // 所有维度均缺少有效样本时，避免调用AI
        if (recentVsPrevious == null
                && weekendVsWeekday == null
                && tags.isEmpty()) {

            throw new AiAnalysisException(
                    400,
                    "当前各组记录样本不足，再多记录几天试试吧"
            );
        }

        return new InsightData(
                recordDays,
                weekendVsWeekday,
                recentVsPrevious,
                tags
        );
    }

    /**
     * 比较工作日和周末的平均心情评分
     */
    private Comparison getDayTypeComparison(
            Long userId,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        List<DayTypeStatisticsVO> list =
                statisticsMapper.selectDayTypeStatistics(
                        userId, startTime, endTime);

        DayTypeStatisticsVO weekday = null;
        DayTypeStatisticsVO weekend = null;

        // 根据日期类型区分，避免依赖数据库返回顺序
        for (DayTypeStatisticsVO item : list) {

            if ("WEEKDAY".equals(item.getDayType())) {
                weekday = item;
            }

            if ("WEEKEND".equals(item.getDayType())) {
                weekend = item;
            }
        }

        // 缺少任意一组时无法进行比较
        if (weekday == null || weekend == null) {
            return null;
        }

        return compare(
                weekday.getRecordDays(),
                weekday.getAverageScore(),
                weekend.getRecordDays(),
                weekend.getAverageScore()
        );
    }

    /**
     * 筛选具有足够样本的标签并计算评分差异
     */
    private List<TagInsightVO> getTagInsights(
            Long userId,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        List<TagInsightVO> list =
                statisticsMapper.selectTagInsights(
                        userId, startTime, endTime);

        List<TagInsightVO> result = new ArrayList<>();

        for (TagInsightVO tag : list) {

            // 选择和未选择该标签都需要足够的记录日
            if (tag.getTaggedDays() < MIN_GROUP_DAYS
                    || tag.getUntaggedDays() < MIN_GROUP_DAYS) {
                continue;
            }

            // 使用原始均分计算差值，避免提前舍入
            BigDecimal difference = tag.getTaggedAverage()
                    .subtract(tag.getUntaggedAverage());

            tag.setScoreDifference(round(difference));

            tag.setTaggedAverage(
                    round(tag.getTaggedAverage()));

            tag.setUntaggedAverage(
                    round(tag.getUntaggedAverage()));

            result.add(tag);
        }

        return result;
    }

    /**
     * 通用评分比较方法
     * 差值 = 对比组平均分 - 基准组平均分
     */
    private Comparison compare(
            long baselineDays,
            BigDecimal baselineAverage,
            long comparedDays,
            BigDecimal comparedAverage) {

        if (baselineDays < MIN_GROUP_DAYS
                || comparedDays < MIN_GROUP_DAYS
                || baselineAverage == null
                || comparedAverage == null) {
            return null;
        }

        BigDecimal difference =
                comparedAverage.subtract(baselineAverage);

        return new Comparison(
                baselineDays,
                round(baselineAverage),
                comparedDays,
                round(comparedAverage),
                round(difference)
        );
    }

    /**
     * 统一保留一位小数
     */
    private BigDecimal round(BigDecimal value) {
        return value.setScale(1, RoundingMode.HALF_UP);
    }

    /**
     * 两组统计数据的比较结果
     */
    public record Comparison(
            long baselineDays,
            BigDecimal baselineAverage,
            long comparedDays,
            BigDecimal comparedAverage,
            BigDecimal difference
    ) {
    }

    /**
     * 提供给AI的汇总数据
     * 不包含用户身份、日记标题及正文
     */
    public record InsightData(
            long recordDays,
            Comparison weekendVsWeekday,
            Comparison recentVsPrevious,
            List<TagInsightVO> tags
    ) {
    }
}