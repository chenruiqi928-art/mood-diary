package cn.xinqing.diary.record;

import cn.xinqing.diary.record.dto.DiarySaveDTO;
import cn.xinqing.diary.tag.TagMapper;
import cn.xinqing.diary.tag.TagVO;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 日记业务逻辑层
 */
@Service
@RequiredArgsConstructor
public class DiaryService {

    // 日记数据访问层
    private final DiaryMapper diaryMapper;

    // 日记标签关联数据访问层
    private final DiaryTagMapper diaryTagMapper;

    // 公共标签数据访问层
    private final TagMapper tagMapper;

        /**
     * 新增心情记录或完整日记
     * 日记与标签关联必须同时保存成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Optional<Long> createDiary(
            Long userId,
            DiarySaveDTO dto) {

        // 1. 获取标签ID并去重
        Set<Long> tagIds = dto.getTagIds() == null
                ? new HashSet<>()
                : new HashSet<>(dto.getTagIds());

        // 2. 校验标签是否真实存在
        if (!tagIds.isEmpty()) {

            Set<Long> validTagIds = tagMapper.findAll()
                    .stream()
                    .map(TagVO::id)
                    .collect(Collectors.toSet());

            // 存在非法标签时终止保存
            if (!validTagIds.containsAll(tagIds)) {
                return Optional.empty();
            }
        }

        // 3. 创建日记实体对象
        Diary diary = new Diary();

        // 4. 设置当前登录用户ID
        diary.setUserId(userId);

        // 5. 设置心情和评分
        diary.setMoodType(dto.getMoodType());
        diary.setMoodScore(
                dto.getMoodScore().intValueExact()
        );

        // 6. 设置记录类型
        int recordType = dto.getRecordType().intValueExact();

        diary.setRecordType(recordType);

        // 7. 完整日记需要保存标题和正文
        if (recordType == 1) {

            String title = dto.getTitle();

            diary.setTitle(
                    title == null || title.isBlank()
                            ? null
                            : title.strip()
            );

            diary.setContent(dto.getContent().strip());
        }

        // 8. 保存日记，时间字段由数据库自动生成
        diaryMapper.insert(diary);

        // 9. 获取数据库生成的日记ID
        Long diaryId = diary.getId();

        // 10. 保存日记与标签的关联关系
        for (Long tagId : tagIds) {

            DiaryTag diaryTag = new DiaryTag();

            diaryTag.setDiaryId(diaryId);
            diaryTag.setTagId(tagId);

            diaryTagMapper.insert(diaryTag);
        }

        // 11. 返回新增的日记ID
        return Optional.of(diaryId);
    }
}