package cn.xinqing.diary.statistics;

import cn.xinqing.diary.statistics.vo.CalendarDayVO;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import cn.xinqing.diary.statistics.vo.OverviewVO;
import cn.xinqing.diary.record.DiaryService;
import cn.xinqing.diary.record.dto.DiaryQueryDTO;
import cn.xinqing.diary.record.vo.DiaryListVO;
import cn.xinqing.diary.common.PageVO;

import java.time.ZoneId;
import cn.xinqing.diary.statistics.vo.TrendVO;

import cn.xinqing.diary.statistics.vo.MoodDistributionVO;
import cn.xinqing.diary.statistics.vo.FactorStatisticsVO;

import cn.xinqing.diary.statistics.vo.RecordStreakVO;

/**
 * 情绪统计业务层
 */
@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final StatisticsMapper statisticsMapper;
    private final DiaryService diaryService;

    // 统一使用东八区时间
    private static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Shanghai");

        /**
         * 统计时间范围
         * 统一采用左闭右开区间
         */
        private record DateRange(
                LocalDateTime startTime,
                LocalDateTime endTime
        ) {
        }


        /**
         * 计算最近指定天数的统计范围
         * 包含今天，统一使用东八区时间
         */
        private DateRange getDateRange(int days) {

        LocalDate today = LocalDate.now(ZONE_ID);

        // 统计开始日期的零点
        LocalDateTime startTime =
                today.minusDays(days - 1).atStartOfDay();

        // 明天零点
        LocalDateTime endTime =
                today.plusDays(1).atStartOfDay();

        return new DateRange(startTime, endTime);
        }


    /**
     * 获取指定月份的心情日历
     *
     * @param userId 当前用户ID
     * @param month 查询月份
     * @return 该月份每天的心情统计
     */
    public List<CalendarDayVO> getCalendar(
            Long userId,
            YearMonth month
    ) {

        // 获取当月第一天零点
        LocalDateTime startTime =
                month.atDay(1).atStartOfDay();

        // 获取下个月第一天零点
        LocalDateTime endTime =
                month.plusMonths(1).atDay(1).atStartOfDay();

        // 查询数据库中有记录的日期
        List<CalendarDayVO> records =
                statisticsMapper.selectCalendar(
                        userId,
                        startTime,
                        endTime
                );

        // 将查询结果按照日期存入Map
        Map<LocalDate, CalendarDayVO> recordMap =
                new HashMap<>();

        for (CalendarDayVO record : records) {

            // 平均评分四舍五入，保留一位小数
            record.setAverageScore(
                    record.getAverageScore()
                            .setScale(1, RoundingMode.HALF_UP)
            );

            recordMap.put(record.getDate(), record);
        }

        // 创建完整的日历结果列表
        List<CalendarDayVO> result = new ArrayList<>();

        // 遍历当月的每一天
        for (int day = 1; day <= month.lengthOfMonth(); day++) {

            LocalDate date = month.atDay(day);

            CalendarDayVO calendarDay = recordMap.get(date);

            // 没有记录的日期，补充空数据
            if (calendarDay == null) {

                calendarDay = new CalendarDayVO();

                calendarDay.setDate(date);
                calendarDay.setRecordCount(0L);
                calendarDay.setAverageScore(null);
                calendarDay.setMoodType(null);
            }

            result.add(calendarDay);
        }

        return result;
    }



    /**
     * 获取首页统计概览
     */
    public OverviewVO getOverview(Long userId) {

        // 获取东八区当前月份
        YearMonth currentMonth = YearMonth.now(ZONE_ID);

        // 本月第一天零点
        LocalDateTime startTime =
                currentMonth.atDay(1).atStartOfDay();

        // 下个月第一天零点
        LocalDateTime endTime =
                currentMonth.plusMonths(1).atDay(1).atStartOfDay();

        // 查询累计记录次数和本月平均评分
        OverviewVO overview = statisticsMapper.selectOverview(
                userId,
                startTime,
                endTime
        );

        // 本月存在记录时，平均评分保留一位小数
        if (overview.getMonthAverage() != null) {

            overview.setMonthAverage(
                    overview.getMonthAverage()
                            .setScale(1, RoundingMode.HALF_UP)
            );
        }

        // 创建分页查询条件，获取最近5条日记
        DiaryQueryDTO query = new DiaryQueryDTO();

        query.setPage(1);
        query.setPageSize(5);

        // 复用已有的日记分页查询业务
        PageVO<DiaryListVO> diaryPage =
                diaryService.getDiaryPage(userId, query);

        // 设置最近日记列表
        overview.setRecentDiaries(diaryPage.getRecords());

        return overview;
    }


    /**
     * 获取最近7天或30天的情绪趋势
     *
     * @param userId 当前用户ID
     * @param days 统计天数
     */
    public List<TrendVO> getTrend(Long userId, int days) {

        // 获取统一的统计时间范围
        DateRange range = getDateRange(days);

        // 获取开始日期，用于后续补齐空日期
        LocalDate startDate = range.startTime().toLocalDate();

        // 查询数据库中的每日平均评分
        List<TrendVO> records = statisticsMapper.selectTrend(
                userId,
                range.startTime(),
                range.endTime()
        );

        // 按日期建立索引
        Map<LocalDate, TrendVO> recordMap = new HashMap<>();

        for (TrendVO record : records) {

            // 平均评分保留一位小数
            record.setAverageScore(
                    record.getAverageScore()
                            .setScale(1, RoundingMode.HALF_UP)
            );

            recordMap.put(record.getDate(), record);
        }

        // 创建完整的趋势数据列表
        List<TrendVO> result = new ArrayList<>();

        // 补齐统计区间内的每一天
        for (int i = 0; i < days; i++) {

            LocalDate date = startDate.plusDays(i);

            TrendVO trend = recordMap.get(date);

            // 没有记录的日期保留空值
            if (trend == null) {

                trend = new TrendVO();

                trend.setDate(date);
                trend.setAverageScore(null);
            }

            result.add(trend);
        }

        return result;
    }



        /**
         * 获取心情分布统计
         *
         * @param userId 当前用户ID
         * @param days 统计天数
         */
        public List<MoodDistributionVO> getMoodDistribution(
                Long userId,
                int days
        ) {

        // 获取统一的统计时间范围
        DateRange range = getDateRange(days);

        // 查询各种心情出现的次数
        return statisticsMapper.selectMoodDistribution(
                userId,
                range.startTime(),
                range.endTime()
        );
        }

        /**
         * 获取影响因素统计
         *
         * @param userId 当前用户ID
         * @param days 统计天数
         */
        public List<FactorStatisticsVO> getFactorStatistics(
                Long userId,
                int days
        ) {

        // 获取统一的统计时间范围
        DateRange range = getDateRange(days);

        // 查询各标签出现次数和关联平均评分
        List<FactorStatisticsVO> records =
                statisticsMapper.selectFactorStatistics(
                        userId,
                        range.startTime(),
                        range.endTime()
                );

        // 平均评分四舍五入，保留一位小数
        for (FactorStatisticsVO record : records) {

                record.setAverageScore(
                        record.getAverageScore()
                                .setScale(1, RoundingMode.HALF_UP)
                );
        }

        return records;
        }


        /**
         * 获取指定年份的情绪热力图数据
         *
         * @param userId 当前登录用户ID
         * @param year 查询年份
         * @return 有记录日期的每日心情统计
         */
        public List<CalendarDayVO> getYearlyHeatmap(
                Long userId,
                int year
        ) {

        // 限制年份范围，确保下一年仍在数据库支持范围内
        if (year < 1000 || year > 9998) {
                throw new IllegalArgumentException("年份超出查询范围");
        }

        // 获取当年1月1日零点
        LocalDateTime startTime =
                LocalDate.of(year, 1, 1).atStartOfDay();

        // 获取下一年1月1日零点
        LocalDateTime endTime =
                startTime.plusYears(1);

        // 复用心情日历的每日统计查询
        List<CalendarDayVO> records =
                statisticsMapper.selectCalendar(
                        userId,
                        startTime,
                        endTime
                );

        // 每日平均评分保留一位小数
        for (CalendarDayVO record : records) {

                record.setAverageScore(
                        record.getAverageScore()
                                .setScale(1, RoundingMode.HALF_UP)
                );
        }

        // 无记录日期由前端统一显示为灰色
        return records;
        }


        /**
         * 获取用户连续记录统计
         * 包括当前连续天数、历史最长连续天数和累计记录天数
         */
        public RecordStreakVO getRecordStreak(Long userId) {

        // 获取东八区当前日期
        LocalDate today = LocalDate.now(ZONE_ID);

        // 查询截至今天的全部记录日期
        List<LocalDate> dates =
                statisticsMapper.selectRecordDates(
                        userId,
                        today.plusDays(1).atStartOfDay()
                );

        RecordStreakVO result = new RecordStreakVO();

        // 去重后的日期数量就是累计记录天数
        result.setTotalDays(dates.size());

        // 没有记录时，三个指标均为0
        if (dates.isEmpty()) {
                return result;
        }

        // 当前连续区间长度
        int streak = 1;

        // 历史最长连续区间长度
        int longestStreak = 1;

        // 从第二个日期开始，与前一天进行比较
        for (int i = 1; i < dates.size(); i++) {

                LocalDate previous = dates.get(i - 1);
                LocalDate current = dates.get(i);

                // 相邻日期连续，累计天数
                if (current.equals(previous.plusDays(1))) {
                streak++;
                } else {
                // 日期中断，重新开始计算
                streak = 1;
                }

                // 更新历史最长连续记录天数
                longestStreak = Math.max(longestStreak, streak);
        }

        // 获取最近一次记录日期
        LocalDate lastDate = dates.get(dates.size() - 1);

        // 今天或昨天有记录，连续状态仍然有效
        if (lastDate.equals(today)
                || lastDate.equals(today.minusDays(1))) {

                result.setCurrentStreak(streak);

        } else {

                // 昨天和今天都没有记录，连续状态中断
                result.setCurrentStreak(0);
        }

        result.setLongestStreak(longestStreak);

        return result;
        }



       

}