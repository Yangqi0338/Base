package com.newzkl.platform.base.biz.course.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseCategoryRepository;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseChapterRepository;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseChapterWatchRecordRepository;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseCollectRepository;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseRepository;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.LecturerRepository;
import com.newzkl.platform.base.biz.course.domain.service.LearningContentDomain;
import com.newzkl.platform.base.biz.course.model.category.res.CourseCategoryRes;
import com.newzkl.platform.base.biz.course.model.chapter.req.CourseChapterReq;
import com.newzkl.platform.base.biz.course.model.course.vo.CourseExpandVO;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCollectQuery;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningContentQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningContentReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningCollectRes;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningContentRes;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningRecentRes;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningRecentWatchRes;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 学习内容领域服务实现, 身份取当前登录人
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class LearningContentDomainImpl implements LearningContentDomain {
    private final CourseRepository courseRepository;
    private final CourseCategoryRepository courseCategoryRepository;
    private final CourseChapterRepository courseChapterRepository;
    private final LecturerRepository lecturerRepository;
    private final CourseCollectRepository courseCollectRepository;
    private final CourseChapterWatchRecordRepository courseChapterWatchRecordRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LearningContentRes addContent(LearningContentReq req) {
        CourseExpandVO expand = checkContent(req);
        if (req.getPublishTime() == null) {
            req.setPublishTime(LocalDateTime.now());
        }
        Long id = courseRepository.saveLearning(req, expand);
        createPlaceholderChapter(id, req);
        return getContentById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LearningContentRes editContent(LearningContentReq req) {
        getContentById(req.getId());
        CourseExpandVO expand = checkContent(req);
        courseRepository.saveLearning(req, expand);
        syncPlaceholderChapter(req.getId());
        return getContentById(req.getId());
    }

    @Override
    public LearningContentRes getContentById(Long id) {
        LearningContentRes res = courseRepository.detailLearning(id);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "学习内容记录不存在");
        fillCollectState(res);
        return res;
    }

    @Override
    public IPage<LearningContentRes> pageContent(LearningContentQuery query) {
        return courseRepository.pageLearning(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteContent(Long id) {
        LearningContentRes exist = getContentById(id);
        ThrowsException.isTrue(exist.getIsEnabled() == CommonEnum.YesOrNo.YES, BaseErrorCode.PARAM, "上架中的内容不可删除, 请先下架");
        return courseRepository.delete(List.of(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchShelfContent(List<Long> idList, CommonEnum.YesOrNo isEnabled) {
        ThrowsException.isTrue(idList == null || idList.isEmpty(), BaseErrorCode.PARAM, "内容主键列表不能为空");
        ThrowsException.isNull(isEnabled, BaseErrorCode.PARAM, "目标状态不能为空");
        for (Long id : idList) {
            LearningContentRes exist = courseRepository.detailLearning(id);
            if (exist == null || exist.getIsEnabled() == isEnabled) {
                continue;
            }
            if (isEnabled == CommonEnum.YesOrNo.YES && !isShapeComplete(exist)) {
                continue;
            }
            courseRepository.updateEnabled(id, isEnabled);
        }
    }

    @Override
    public IPage<LearningContentRes> visibleContentPage(LearningContentQuery query) {
        return courseRepository.pageVisible(query);
    }

    @Override
    public LearningContentRes visibleContentDetail(Long id) {
        LearningContentRes res = courseRepository.detailVisible(id);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "内容不存在或已下架");
        fillCollectState(res);
        return res;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void collect(Long courseId, CommonEnum.YesOrNo isCollect) {
        ThrowsException.isNull(courseId, BaseErrorCode.PARAM, "内容主键不能为空");
        ThrowsException.isNull(isCollect, BaseErrorCode.PARAM, "目标状态不能为空");
        Long userId = SecurityUtils.getAccountId();
        if (isCollect == CommonEnum.YesOrNo.NO) {
            courseCollectRepository.uncollect(userId, courseId);
            return;
        }
        if (courseCollectRepository.getByUserIdAndCourseId(userId, courseId) != null) {
            return;
        }
        LearningContentRes content = courseRepository.detailLearning(courseId);
        ThrowsException.isNull(content, BaseErrorCode.NODATA, "学习内容记录不存在");
        Long deletedId = courseCollectRepository.getDeletedId(userId, courseId);
        if (deletedId != null) {
            courseCollectRepository.recover(deletedId);
            return;
        }
        // detailLearning 身份口径固定 PLATFORM, 收藏行身份与其一致
        courseCollectRepository.save(userId, courseId, AccountEnum.Identity.PLATFORM);
    }

    @Override
    public IPage<LearningContentRes> pageCollect(LearningCollectQuery query) {
        query.setAccountId(SecurityUtils.getAccountId());
        query.setIdentity(AccountEnum.Identity.PLATFORM);
        IPage<LearningCollectRes> collectPage = courseCollectRepository.pageCollect(query);
        Map<Long, LearningContentRes> contentMap = courseRepository.listLearningByIds(
                        collectPage.getRecords().stream().map(LearningCollectRes::getCourseId).toList()).stream()
                .collect(Collectors.toMap(LearningContentRes::getId, Function.identity()));
        List<LearningContentRes> records = collectPage.getRecords().stream()
                .map(collect -> {
                    LearningContentRes content = contentMap.get(collect.getCourseId());
                    if (content == null) {
                        return null;
                    }
                    content.setIsCollected(true);
                    content.setCollectTime(collect.getCollectTime());
                    return content;
                })
                .filter(Objects::nonNull)
                .toList();
        Page<LearningContentRes> result = new Page<>(collectPage.getCurrent(), collectPage.getSize(), collectPage.getTotal());
        result.setRecords(records);
        return result;
    }

    @Override
    public List<LearningRecentRes> recentLearning(Integer limit) {
        int safeLimit = (limit == null || limit <= 0) ? 10 : limit;
        List<LearningRecentWatchRes> watchList = courseChapterWatchRecordRepository.listRecentByUserId(
                SecurityUtils.getAccountId(), AccountEnum.Identity.PLATFORM, safeLimit);
        Map<Long, LearningContentRes> contentMap = courseRepository.listLearningByIds(
                        watchList.stream().map(LearningRecentWatchRes::getCourseId).toList()).stream()
                .collect(Collectors.toMap(LearningContentRes::getId, Function.identity()));
        return watchList.stream()
                .map(watch -> {
                    LearningContentRes content = contentMap.get(watch.getCourseId());
                    if (content == null) {
                        return null;
                    }
                    LearningRecentRes res = new LearningRecentRes();
                    res.setCourseId(watch.getCourseId());
                    res.setTitle(content.getTitle());
                    res.setWatchTime(watch.getWatchTime());
                    return res;
                })
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * 回填当前登录人对内容的收藏状态
     *
     * @param content 内容视图
     */
    private void fillCollectState(LearningContentRes content) {
        List<LearningCollectRes> collects = courseCollectRepository.listByUserIdAndCourseIds(
                SecurityUtils.getAccountId(), List.of(content.getId()));
        content.setIsCollected(!collects.isEmpty());
    }

    /**
     * 上架完整性校验
     *
     * <p>内容不区分图文/视频形态, 正文富文本非空即完整</p>
     *
     * @param content 内容出参
     * @return 是否完整
     */
    private boolean isShapeComplete(LearningContentRes content) {
        return StrUtil.isNotBlank(content.getDetails());
    }

    /**
     * 内容写前跨库校验并构建扩展快照
     *
     * <p>必填/长度/取值范围等字段级约束由 {@code LearningContentReq} 的 jakarta 校验注解在入口层完成,
     * 此处只做分类与发布人的存在性校验; 分类名称/发布人名称快照由服务端回填, 经 expand 落库,
     * 客户端传值不生效</p>
     *
     * @param req 学习内容入参
     * @return 扩展快照(分类名称/发布人名称), 随写参数落库
     */
    private CourseExpandVO checkContent(LearningContentReq req) {
        List<String> categoryNames = new ArrayList<>();
        for (Long categoryId : req.getCategoryIds()) {
            CourseCategoryRes category = courseCategoryRepository.detail(categoryId, SecurityUtils.getIdentity());
            ThrowsException.isNull(category, BaseErrorCode.NODATA, "学习分类记录不存在");
            categoryNames.add(category.getCategoryName());
        }
        LecturerRes publisher = lecturerRepository.detail(req.getPublisherId(), SecurityUtils.getIdentity());
        ThrowsException.isNull(publisher, BaseErrorCode.NODATA, "发布人记录不存在");
        CourseExpandVO expand = new CourseExpandVO();
        expand.setCategoryNames(categoryNames);
        expand.setLecturerName(publisher.getLecturerName());
        return expand;
    }

    /**
     * 新增后创建占位章节
     *
     * <p>内容不区分图文/视频形态, 占位章节不挂媒体地址</p>
     *
     * @param courseId 内容主键
     * @param req      学习内容入参
     */
    private void createPlaceholderChapter(Long courseId, LearningContentReq req) {
        CourseChapterReq chapter = new CourseChapterReq();
        chapter.setCourseId(courseId);
        chapter.setTitle("第一章");
        chapter.setChapterNum(1);
        chapter.setDurationCentisecond(0.0);
        chapter.setPublishTime(req.getPublishTime());
        courseChapterRepository.save(chapter);
    }

    /**
     * 编辑后同步占位章节
     *
     * @param courseId 内容主键
     */
    private void syncPlaceholderChapter(Long courseId) {
        courseChapterRepository.listByCourseId(courseId).stream()
                .filter(chapter -> Objects.equals(chapter.getChapterNum(), 1))
                .findFirst()
                .ifPresent(chapter -> {
                    CourseChapterReq update = new CourseChapterReq();
                    update.setId(chapter.getId());
                    update.setCourseId(courseId);
                    update.setTitle("第一章");
                    update.setChapterNum(1);
                    courseChapterRepository.save(update);
                });
    }
}
