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

        // 获取东八区今天的日期
        LocalDate today = LocalDate.now(ZONE_ID);

        // 计算统计开始日期，包含今天
        LocalDate startDate = today.minusDays(days - 1);

        // 开始日期的零点
        LocalDateTime startTime = startDate.atStartOfDay();

        // 明天零点作为查询结束时间
        LocalDateTime endTime = today.plusDays(1).atStartOfDay();

        // 查询数据库中的每日平均评分
        List<TrendVO> records = statisticsMapper.selectTrend(
                userId,
                startTime,
                endTime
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


}