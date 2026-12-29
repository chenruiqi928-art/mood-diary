package cn.xinqing.diary.ai;

import cn.xinqing.diary.ai.vo.WeeklyReportVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI情绪周报生成器
 * 负责组装统计数据、调用模型及解析结果
 */
@Service
@RequiredArgsConstructor
public class WeeklyReportGenerator {

    private final WeeklyReportService weeklyReportService;

    private final AiClient aiClient;

    private final AiResultParser aiResultParser;

    private final ObjectMapper objectMapper;

    // 防止同一用户重复生成周报
    private final Set<Long> generatingUsers =
            ConcurrentHashMap.newKeySet();

    /**
     * 生成本周情绪报告
     */
    public WeeklyReportVO generate(Long userId) {

        // 检查是否正在生成周报
        if (!generatingUsers.add(userId)) {
            throw new AiAnalysisException(
                    409,
                    "周报正在生成中，请稍后再试"
            );
        }

        try {
            // 查询本周统计数据
            WeeklyReportService.WeeklyData data =
                    weeklyReportService.getWeeklyData(userId);

            // 将统计数据转换为JSON
            String content = buildContent(data);

            // 调用DeepSeek生成周报
            String response = aiClient.chat(
                    AiPrompt.WEEKLY_REPORT,
                    content
            );

                // 解析并校验模型返回结果
                WeeklyReportVO result =
                        aiResultParser.parseWeeklyReport(response);

                // AI生成成功后保存周报
                weeklyReportService.saveWeeklyReport(
                        userId,
                        data,
                        result
                );

                // 返回周报给前端
                return result;

        } finally {
            // 无论成功还是失败，都解除生成限制
            generatingUsers.remove(userId);
        }
    }

    /**
     * 组装发送给AI的统计数据
     * 仅发送必要的汇总信息，保护用户隐私
     */
    private String buildContent(
            WeeklyReportService.WeeklyData data
    ) {

        try {
            // 提取常用标签及出现次数
            var factors = data.factors()
                    .stream()
                    .limit(5)
                    .map(item -> Map.of(
                            "tagName", item.getTagName(),
                            "recordCount", item.getRecordCount()
                    ))
                    .toList();

            // 构建周报输入数据
            Map<String, Object> content = Map.of(
                    "recordCount",
                    data.statistics().getRecordCount(),

                    "recordDays",
                    data.statistics().getRecordDays(),

                    "averageScore",
                    data.statistics().getAverageScore(),

                    "distribution",
                    data.distribution(),

                    "factors",
                    factors
            );

            return objectMapper.writeValueAsString(content);

        } catch (JacksonException e) {
            throw new IllegalStateException(
                    "周报统计数据转换失败"
            );
        }
    }
}