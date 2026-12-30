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

import cn.xinqing.diary.common.PageVO;
import cn.xinqing.diary.record.dto.DiaryQueryDTO;
import cn.xinqing.diary.record.vo.DiaryListVO;
import cn.xinqing.diary.record.vo.DiaryTagVO;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import cn.xinqing.diary.record.vo.DiaryDetailVO;

import java.util.Objects;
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
        /**
     * 分页查询当前用户的日记列表
     * 支持关键词、日期、心情筛选
     */
    @Transactional(readOnly = true)
    public PageVO<DiaryListVO> getDiaryPage(
            Long userId,
            DiaryQueryDTO query) {

        // 1. 创建分页对象
        Page<DiaryListVO> page = new Page<>(
                query.getPage(),
                query.getPageSize()
        );

        // 2. 去除搜索关键词首尾空白
        if (query.getKeyword() != null) {
            query.setKeyword(query.getKeyword().strip());
        }

        // 3. 构造日期查询区间
        LocalDateTime startTime = null;
        LocalDateTime endTime = null;

        if (query.getDate() != null) {

            // 当天零点
            startTime = query.getDate().atStartOfDay();

            // 第二天零点
            endTime = query.getDate()
                    .plusDays(1)
                    .atStartOfDay();
        }

        // 4. 分页查询日记
        Page<DiaryListVO> result =
                diaryMapper.selectDiaryPage(
                        page,
                        userId,
                        query,
                        startTime,
                        endTime
                );

        // 5. 获取当前页记录
        List<DiaryListVO> records = result.getRecords();

        // 6. 当前页有数据时才查询关联标签
        if (!records.isEmpty()) {

            // 提取所有日记ID
            List<Long> diaryIds = records.stream()
                    .map(DiaryListVO::getId)
                    .toList();

            // 批量查询关联标签
            List<DiaryTagVO> diaryTags =
                    diaryTagMapper.findByDiaryIds(
                            userId,
                            diaryIds
                    );

            // 按日记ID对标签进行分组
            Map<Long, List<TagVO>> tagMap =
                    diaryTags.stream()
                            .collect(Collectors.groupingBy(
                                    DiaryTagVO::getDiaryId,

                                    Collectors.mapping(
                                            tag -> new TagVO(
                                                    tag.getTagId(),
                                                    tag.getTagName()
                                            ),
                                            Collectors.toList()
                                    )
                            ));

            // 将对应标签填充到每篇日记
            for (DiaryListVO diary : records) {

                diary.setTags(
                        tagMap.getOrDefault(
                                diary.getId(),
                                List.of()
                        )
                );
            }
        }

        // 7. 封装并返回分页结果
        return new PageVO<>(
                result.getTotal(),
                result.getCurrent(),
                result.getSize(),
                records
        );
    }

        /**
         * 查询当前用户的日记详情
         */
        @Transactional(readOnly = true)
        public Optional<DiaryDetailVO> getDiaryDetail(
                Long userId,
                Long diaryId) {

        // 1. 查询属于当前用户的日记
        DiaryDetailVO diary =
                diaryMapper.selectDiaryDetail(diaryId, userId);

        // 2. 日记不存在或不属于当前用户
        if (diary == null) {
                return Optional.empty();
        }

        // 3. 查询当前日记关联的影响因素标签
        List<DiaryTagVO> diaryTags =
                diaryTagMapper.findByDiaryIds(
                        userId,
                        List.of(diaryId)
                );

        // 4. 将关联查询结果转换为标签返回对象
        List<TagVO> tags = diaryTags.stream()
                .map(tag -> new TagVO(
                        tag.getTagId(),
                        tag.getTagName()
                ))
                .toList();

        // 5. 将标签填充到日记详情中
        diary.setTags(tags);

        // 6. 返回完整日记详情
        return Optional.of(diary);
        }

        /**
         * 编辑当前用户的日记
         * 日记、标签关联和AI分析必须在同一事务内处理
         */
        @Transactional(rollbackFor = Exception.class)
        public UpdateResult updateDiary(
                Long userId,
                Long diaryId,
                DiarySaveDTO dto) {

        // 1. 查询并锁定当前用户的日记
        Diary diary = diaryMapper.selectForUpdate(
                diaryId,
                userId
        );

        // 2. 判断日记是否存在
        if (diary == null) {
                return UpdateResult.NOT_FOUND;
        }

        // 3. 获取新的记录类型
        int recordType = dto.getRecordType().intValueExact();

        // 防止完整日记降级造成正文丢失
        if (diary.getRecordType() == 1 && recordType == 0) {
                return UpdateResult.INVALID_TYPE;
        }

        // 4. 获取标签ID并去重
        Set<Long> tagIds = dto.getTagIds() == null
                ? new HashSet<>()
                : new HashSet<>(dto.getTagIds());

        // 5. 校验标签是否合法
        if (!tagIds.isEmpty()) {

                Set<Long> validTagIds = tagMapper.findAll()
                        .stream()
                        .map(TagVO::id)
                        .collect(Collectors.toSet());

                if (!validTagIds.containsAll(tagIds)) {
                return UpdateResult.INVALID_TAG;
                }
        }

        // 6. 保存修改前的正文
        String oldContent = diary.getContent();

        // 7. 更新心情、评分和记录类型
        diary.setMoodType(dto.getMoodType());

        diary.setMoodScore(
                dto.getMoodScore().intValueExact()
        );

        diary.setRecordType(recordType);

        // 8. 处理标题和正文
        if (recordType == 1) {

                String title = dto.getTitle();

                diary.setTitle(
                        title == null || title.isBlank()
                                ? null
                                : title.strip()
                );

                diary.setContent(dto.getContent().strip());

        } else {

                // 快速记录不保存标题和正文
                diary.setTitle(null);
                diary.setContent(null);
        }

        // 9. 判断正文是否发生变化
        boolean contentChanged =
                !Objects.equals(oldContent, diary.getContent());

        // 10. 更新数据库中的日记
        int rows = diaryMapper.updateDiary(diary);

        // 更新异常时抛出异常，触发事务回滚
        if (rows != 1) {
                throw new IllegalStateException("日记更新失败");
        }

        // 11. 删除原有标签关联
        diaryTagMapper.deleteByDiaryId(diaryId);

        // 12. 保存新的标签关联
        for (Long tagId : tagIds) {

                DiaryTag diaryTag = new DiaryTag();

                diaryTag.setDiaryId(diaryId);
                diaryTag.setTagId(tagId);

                diaryTagMapper.insert(diaryTag);
        }

        // 13. 正文变化时清除旧AI分析
        if (contentChanged) {

                diaryMapper.deleteAnalysisByDiaryId(
                        diaryId,
                        userId
                );
        }

        // 14. 返回编辑成功
        return UpdateResult.SUCCESS;
        }


        /**
         * 日记编辑结果
         * 用于区分不同的业务处理结果
         */
        public enum UpdateResult {

        // 编辑成功
        SUCCESS,

        // 日记不存在或不属于当前用户
        NOT_FOUND,

        // 标签不存在
        INVALID_TAG,

        // 不允许将完整日记降级为快速记录
        INVALID_TYPE
        }

        /**
         * 删除当前用户的日记
         * 关联数据由数据库外键自动清理
         */
        @Transactional(rollbackFor = Exception.class)
        public boolean deleteDiary(
                Long userId,
                Long diaryId) {

        // 执行删除操作
        int rows = diaryMapper.deleteDiary(
                diaryId,
                userId
        );

        // 根据受影响行数判断是否删除成功
        return rows == 1;
        }

        /**
         * 修改日记收藏状态
         * 仅允许操作当前用户自己的日记
         */
        @Transactional(rollbackFor = Exception.class)
        public boolean updateFavorite(
                Long userId,
                Long diaryId,
                Boolean favorite) {

        // 1. 查询并锁定当前用户的日记
        Diary diary = diaryMapper.selectForUpdate(
                diaryId,
                userId
        );

        // 2. 日记不存在或不属于当前用户
        if (diary == null) {
                return false;
        }

        // 3. 更新收藏状态
        // 重复提交相同状态也视为成功
        diaryMapper.updateFavorite(
                diaryId,
                userId,
                favorite
        );

        return true;
        }



}