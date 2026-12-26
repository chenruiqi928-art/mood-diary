package cn.xinqing.diary.ai;

import cn.xinqing.diary.ai.vo.AiAnalysisVO;
import cn.xinqing.diary.record.Diary;
import cn.xinqing.diary.record.DiaryMapper;
import cn.xinqing.diary.record.vo.DiaryDetailVO;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import tools.jackson.core.type.TypeReference;
import java.util.List;
import java.util.Optional;
/**
 * AI 情绪分析业务层
 */
@Service
@RequiredArgsConstructor
public class AiAnalysisService {

    private final DiaryMapper diaryMapper;

    private final AiAnalysisMapper aiAnalysisMapper;

    private final AiClient aiClient;

    private final AiResultParser aiResultParser;

    private final ObjectMapper objectMapper;

    private final TransactionTemplate transactionTemplate;

    // 存储正在分析的日记ID，防止重复提交
    private final Set<Long> analyzingDiaries =
            ConcurrentHashMap.newKeySet();

    /**
     * 将AI分析结果转换为数据库实体对象
     */
    private AiAnalysis buildAnalysis(
            Long diaryId,
            AiAnalysisVO result
    ) {
        try {
            AiAnalysis analysis = new AiAnalysis();

            analysis.setDiaryId(diaryId);

            // 将情绪列表转换为JSON字符串
            analysis.setEmotions(
                    objectMapper.writeValueAsString(result.getEmotions())
            );

            analysis.setReason(result.getReason());

            analysis.setComfort(result.getComfort());

            // 将建议列表转换为JSON字符串
            analysis.setSuggestions(
                    objectMapper.writeValueAsString(result.getSuggestions())
            );

            return analysis;

        } catch (JacksonException e) {
            throw new IllegalStateException("AI分析结果转换失败");
        }
    }

    /**
     * 对当前用户的完整日记进行AI分析
     */
    public AiAnalysisVO analyze(Long userId, Long diaryId) {

        // 查询日记，同时校验日记归属
        DiaryDetailVO diary = diaryMapper.selectDiaryDetail(
                diaryId,
                userId
        );

        // 检查日记是否存在
        if (diary == null) {
            throw new AiAnalysisException(404, "日记不存在");
        }

        // 只有完整日记才能进行AI分析
        if (!Integer.valueOf(1).equals(diary.getRecordType())
                || diary.getContent() == null
                || diary.getContent().isBlank()) {

            throw new AiAnalysisException(400, "只有完整日记才能进行AI分析");
        }

        // 防止同一篇日记重复提交
        if (!analyzingDiaries.add(diaryId)) {
            throw new AiAnalysisException(409, "日记正在分析中，请稍后再试");
        }

        try {
            // 调用大语言模型，仅发送日记正文
            String response = aiClient.chat(
                    AiPrompt.DIARY_ANALYSIS,
                    diary.getContent()
            );

            // 解析并校验AI返回结果
            AiAnalysisVO result = aiResultParser.parse(response);

            // 转换为数据库实体对象
            AiAnalysis analysis = buildAnalysis(diaryId, result);

            // 开启事务，检查日记版本并保存结果
            transactionTemplate.executeWithoutResult(status -> {

                // 查询并锁定当前日记
                Diary currentDiary = diaryMapper.selectForUpdate(
                        diaryId,
                        userId
                );

                // 检查分析期间日记是否被删除
                if (currentDiary == null) {
                    throw new AiAnalysisException(404, "日记已被删除");
                }

                // 检查分析期间日记是否被修改
                if (!diary.getUpdateTime().equals(currentDiary.getUpdateTime())) {
                    throw new AiAnalysisException(409, "日记已被修改，请重新分析");
                }

                // 保存或覆盖AI分析结果
                int rows = aiAnalysisMapper.saveOrUpdate(
                        analysis,
                        userId,
                        diary.getUpdateTime()
                );

                if (rows == 0) {
                    throw new IllegalStateException("AI分析结果保存失败");
                }
            });

            // 返回分析结果
            return result;

        } finally {
            // 无论成功还是失败，都解除分析限制
            analyzingDiaries.remove(diaryId);
        }
    }


    /**
     * 查询当前用户已有的AI分析结果
     */
    public Optional<AiAnalysisVO> getAnalysis(
            Long userId,
            Long diaryId
    ) {

        // 查询分析结果，同时验证日记归属
        AiAnalysis analysis = aiAnalysisMapper.selectByDiaryId(
                diaryId,
                userId
        );

        if (analysis == null) {
            return Optional.empty();
        }

        try {
            AiAnalysisVO result = new AiAnalysisVO();

            // 将JSON字符串转换为情绪列表
            result.setEmotions(
                    objectMapper.readValue(
                            analysis.getEmotions(),
                            new TypeReference<List<String>>() {}
                    )
            );

            result.setReason(analysis.getReason());

            result.setComfort(analysis.getComfort());

            // 将JSON字符串转换为建议列表
            result.setSuggestions(
                    objectMapper.readValue(
                            analysis.getSuggestions(),
                            new TypeReference<List<String>>() {}
                    )
            );

            return Optional.of(result);

        } catch (JacksonException e) {
            throw new IllegalStateException("AI分析结果读取失败");
        }
    }

}