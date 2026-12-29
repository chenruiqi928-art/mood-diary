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

import cn.xinqing.diary.ai.vo.WeeklyReportVO;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import java.time.LocalDate;

import tools.jackson.core.type.TypeReference;
import cn.xinqing.diary.ai.vo.WeeklyReportListVO;
import cn.xinqing.diary.common.PageVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.xinqing.diary.ai.vo.WeeklyReportDetailVO;

/**
 * AI情绪周报业务层
 */
@Service
@RequiredArgsConstructor
public class WeeklyReportService {

        private final StatisticsMapper statisticsMapper;
        private final WeeklyReportMapper weeklyReportMapper;

        private final ObjectMapper objectMapper;

        // 统一使用东八区时间
        private static final ZoneId ZONE_ID = ZoneId.of("Asia/Shanghai");

        // 生成周报所需的最少记录天数
        private static final int MIN_RECORD_DAYS = 3;

        /**
         * 封装周报统计数据及统计时间范围
         */
        public record WeeklyData(
                LocalDate weekStart,
                LocalDateTime statisticsEndTime,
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
                WeeklyStatisticsVO statistics = statisticsMapper.selectWeeklyStatistics(
                                userId,
                                startTime,
                                now);

                // 校验实际记录天数
                if (statistics.getRecordDays() < MIN_RECORD_DAYS) {
                        throw new AiAnalysisException(
                                        400,
                                        "本周至少需要记录3天才能生成情绪周报");
                }

                // 周平均评分保留一位小数
                statistics.setAverageScore(
                                statistics.getAverageScore()
                                                .setScale(1, RoundingMode.HALF_UP));

                // 查询本周每日情绪趋势
                List<TrendVO> trend = statisticsMapper.selectTrend(
                                userId,
                                startTime,
                                now);

                for (TrendVO item : trend) {
                        item.setAverageScore(
                                        item.getAverageScore()
                                                        .setScale(1, RoundingMode.HALF_UP));
                }

                // 查询本周心情分布
                List<MoodDistributionVO> distribution = statisticsMapper.selectMoodDistribution(
                                userId,
                                startTime,
                                now);

                // 查询本周影响因素
                List<FactorStatisticsVO> factors = statisticsMapper.selectFactorStatistics(
                                userId,
                                startTime,
                                now);

                for (FactorStatisticsVO item : factors) {
                        item.setAverageScore(
                                        item.getAverageScore()
                                                        .setScale(1, RoundingMode.HALF_UP));
                }

        // 返回统计数据及对应的时间范围
        return new WeeklyData(
                startTime.toLocalDate(),
                now,
                statistics,
                trend,
                distribution,
                factors
        );
}


        /**
         * 保存AI生成的情绪周报。
         * 同一用户同一周重复生成时更新原有周报。
         */
        @Transactional
        public void saveWeeklyReport(
                Long userId,
                WeeklyData data,
                WeeklyReportVO result
        ) {
        WeeklyReport report = new WeeklyReport();

        // 设置周报所属用户
        report.setUserId(userId);

        // 设置本周一至周日的日期范围
        report.setWeekStart(data.weekStart());
        report.setWeekEnd(data.weekStart().plusDays(6));

        // 保存本次统计截止时间
        report.setStatisticsEndTime(data.statisticsEndTime());

        // 保存本次生成周报时的统计数据快照
        report.setRecordCount(
                data.statistics().getRecordCount()
        );

        report.setRecordDays(
                Math.toIntExact(data.statistics().getRecordDays())
        );

        report.setAvgScore(
                data.statistics().getAverageScore()
        );

        // 保存AI生成的情绪总结
        report.setSummary(result.getSummary());

        // 将行动建议列表转换为JSON字符串
        try {
                report.setSuggestions(
                        objectMapper.writeValueAsString(
                                result.getSuggestions()
                        )
                );
        } catch (JacksonException e) {
                throw new IllegalStateException(
                        "周报行动建议转换失败"
                );
        }

        // 新增或更新周报
        weeklyReportMapper.saveOrUpdate(report);
        }


        /**
         * 查询当前用户本周已经生成的周报。
         * 仅读取数据库，不重复调用AI。
         */
        @Transactional(readOnly = true)
        public WeeklyReportVO getCurrentWeeklyReport(Long userId) {

        // 计算东八区本周一的日期
        LocalDate weekStart = LocalDate.now(ZONE_ID)
                .with(TemporalAdjusters.previousOrSame(
                        DayOfWeek.MONDAY
                ));

        // 查询当前用户本周的周报
        WeeklyReport report =
                weeklyReportMapper.selectByWeek(userId, weekStart);

        // 本周尚未生成周报
        if (report == null) {
                return null;
        }

        // 转换为前端需要的返回对象
        WeeklyReportVO result = new WeeklyReportVO();

        result.setSummary(report.getSummary());

        // 将数据库中的JSON字符串转换为建议列表
        try {
                result.setSuggestions(
                        objectMapper.readValue(
                                report.getSuggestions(),
                                new TypeReference<List<String>>() {}
                        )
                );
        } catch (JacksonException e) {
                throw new IllegalStateException(
                        "周报行动建议解析失败"
                );
        }

        return result;
        }



        /**
         * 分页查询当前用户的历史周报
         */
        @Transactional(readOnly = true)
        public PageVO<WeeklyReportListVO> getHistoryPage(
                Long userId,
                int page,
                int pageSize
        ) {

        // 校验分页参数，避免一次查询过多数据
        if (page < 1 || pageSize < 1 || pageSize > 20) {
                throw new AiAnalysisException(
                        400,
                        "分页参数不正确"
                );
        }

        // 创建分页对象
        Page<WeeklyReportListVO> pageRequest =
                new Page<>(page, pageSize);

        // 查询当前用户的周报
        Page<WeeklyReportListVO> result =
                weeklyReportMapper.selectHistoryPage(
                        pageRequest,
                        userId
                );

        // 转换为项目统一分页返回对象
        return new PageVO<>(
                result.getTotal(),
                result.getCurrent(),
                result.getSize(),
                result.getRecords()
        );
        }

        /**
         * 查询当前用户的指定周报详情
         */
        @Transactional(readOnly = true)
        public WeeklyReportDetailVO getReportDetail(
                Long userId,
                Long id
        ) {

        // 查询本人拥有的周报
        WeeklyReport report =
                weeklyReportMapper.selectByIdAndUserId(
                        id,
                        userId
                );

        // 不区分记录不存在和无权访问，避免泄露他人信息
        if (report == null) {
                throw new AiAnalysisException(
                        404,
                        "周报不存在"
                );
        }

        // 封装周报详情
        WeeklyReportDetailVO result =
                new WeeklyReportDetailVO();

        result.setId(report.getId());
        result.setWeekStart(report.getWeekStart());
        result.setWeekEnd(report.getWeekEnd());
        result.setStatisticsEndTime(report.getStatisticsEndTime());

        result.setRecordCount(report.getRecordCount());
        result.setRecordDays(report.getRecordDays());
        result.setAvgScore(report.getAvgScore());

        result.setSummary(report.getSummary());
        result.setCreateTime(report.getCreateTime());
        result.setUpdateTime(report.getUpdateTime());

        // 将JSON字符串转换为行动建议列表
        try {
                result.setSuggestions(
                        objectMapper.readValue(
                                report.getSuggestions(),
                                new TypeReference<List<String>>() {}
                        )
                );
        } catch (JacksonException e) {
                throw new IllegalStateException(
                        "周报行动建议解析失败"
                );
        }

        return result;
        }
        /**
         * 删除当前用户自己的周报
         * 不影响原始日记和单篇AI分析
         */
        @Transactional
        public void deleteReport(Long userId, Long id) {

        // 根据周报ID和当前用户ID执行删除
        int count = weeklyReportMapper.deleteByIdAndUserId(
                id,
                userId
        );

        // 删除数量为0，说明记录不存在或不属于当前用户
        if (count == 0) {
                throw new AiAnalysisException(
                        404,
                        "周报不存在"
                );
        }
        }

}