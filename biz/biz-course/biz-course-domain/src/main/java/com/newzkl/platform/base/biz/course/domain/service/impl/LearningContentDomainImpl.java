package com.newzkl.platform.base.biz.course.domain.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseCategoryRepository;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseChapterRepository;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseRepository;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.LecturerRepository;
import com.newzkl.platform.base.biz.course.domain.service.LearningContentDomain;
import com.newzkl.platform.base.biz.course.model.chapter.req.CourseChapterReq;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.biz.course.model.course.req.CourseReq;
import com.newzkl.platform.base.biz.course.model.course.res.CourseRes;
import com.newzkl.platform.base.biz.course.model.category.res.CourseCategoryRes;
import com.newzkl.platform.base.biz.course.model.lecturer.res.LecturerRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseRes addContent(CourseReq req) {
        checkContent(req);
        req.setIdentity(SecurityUtils.getIdentity());
        if (req.getPublishTime() == null) {
            req.setPublishTime(LocalDateTime.now());
        }
        req.setCourseNo(courseRepository.nextPlatformCourseNo());
        Long id = courseRepository.saveBase(req);
        createPlaceholderChapter(id, req);
        return getContentById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseRes editContent(CourseReq req) {
        getContentById(req.getId());
        checkContent(req);
        req.setIdentity(SecurityUtils.getIdentity());
        courseRepository.saveBase(req);
        syncPlaceholderChapter(req);
        return getContentById(req.getId());
    }

    @Override
    public CourseRes getContentById(Long id) {
        CourseRes res = courseRepository.detailLearning(id);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "学习内容记录不存在");
        return res;
    }

    @Override
    public IPage<CourseRes> pageContent(CourseQuery query) {
        return courseRepository.pageLearning(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteContent(Long id) {
        CourseRes exist = getContentById(id);
        ThrowsException.isTrue(exist.getIsEnabled() == CommonEnum.YesOrNo.YES, BaseErrorCode.PARAM, "上架中的内容不可删除, 请先下架");
        return courseRepository.delete(List.of(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchShelfContent(List<Long> idList, CommonEnum.YesOrNo isEnabled) {
        ThrowsException.isTrue(idList == null || idList.isEmpty(), BaseErrorCode.PARAM, "内容主键列表不能为空");
        ThrowsException.isNull(isEnabled, BaseErrorCode.PARAM, "目标状态不能为空");
        for (Long id : idList) {
            CourseRes exist = courseRepository.detailLearning(id);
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
    public IPage<CourseRes> visibleContentPage(CourseQuery query) {
        query.setIdentity(SecurityUtils.getIdentity());
        return courseRepository.pageVisible(query);
    }

    @Override
    public CourseRes visibleContentDetail(Long id) {
        CourseQuery query = new CourseQuery();
        query.setIdList(List.of(id));
        query.setIdentity(SecurityUtils.getIdentity());
        CourseRes res = courseRepository.detailVisible(id);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "内容不存在或已下架");
        return res;
    }

    private boolean isShapeComplete(CourseRes content) {
        return StrUtil.isNotBlank(content.getVideoUrl()) || StrUtil.isNotBlank(content.getDetails());
    }

    private void checkContent(CourseReq req) {
        int titleLength = StrUtil.trimToEmpty(req.getTitle()).length();
        ThrowsException.isTrue(titleLength < 10 || titleLength > 50, BaseErrorCode.PARAM, "标题需为10-50字");
        int introLength = StrUtil.trimToEmpty(req.getIntro()).length();
        ThrowsException.isTrue(introLength < 10 || introLength > 200, BaseErrorCode.PARAM, "摘要需为10-200字");
        ThrowsException.isTrue(req.getSortValue() == null || req.getSortValue() < 1 || req.getSortValue() > 999,
                BaseErrorCode.PARAM, "排序值需为1-999");
        ThrowsException.isTrue(req.getChannels() == null || req.getChannels().isEmpty(),
                BaseErrorCode.PARAM, "可见渠道不能为空");
        ThrowsException.isTrue(StrUtil.isBlank(req.getVideoUrl()) && StrUtil.isBlank(req.getDetails()),
                BaseErrorCode.PARAM, "视频地址与图文详情至少填写一项");
        ThrowsException.isTrue(req.getCategoryIds() == null || req.getCategoryIds().isEmpty(),
                BaseErrorCode.PARAM, "分类不能为空");
        List<String> categoryNames = new ArrayList<>();
        for (Long categoryId : req.getCategoryIds()) {
            CourseCategoryRes category = courseCategoryRepository.detail(categoryId, SecurityUtils.getIdentity());
            ThrowsException.isNull(category, BaseErrorCode.NODATA, "学习分类记录不存在");
            categoryNames.add(category.getCategoryName());
        }
        // 分类名称快照由服务端回填, 经 expand 落库, 客户端传值不生效
        req.setCategoryNames(categoryNames);
        ThrowsException.isNull(req.getLecturerId(), BaseErrorCode.PARAM, "发布人不能为空");
        LecturerRes publisher = lecturerRepository.detail(req.getLecturerId(), SecurityUtils.getIdentity());
        ThrowsException.isNull(publisher, BaseErrorCode.NODATA, "发布人记录不存在");
        req.setLecturerName(publisher.getLecturerName());
    }

    private void createPlaceholderChapter(Long courseId, CourseReq req) {
        CourseChapterReq chapter = new CourseChapterReq();
        chapter.setCourseId(courseId);
        chapter.setTitle("第一章");
        chapter.setChapterNum(1);
        chapter.setDurationCentisecond(0.0);
        chapter.setSelfMediaUrl(req.getVideoUrl());
        chapter.setPublishTime(req.getPublishTime());
        courseChapterRepository.save(chapter);
    }

    private void syncPlaceholderChapter(CourseReq req) {
        courseChapterRepository.listByCourseId(req.getId()).stream()
                .filter(chapter -> Objects.equals(chapter.getChapterNum(), 1))
                .findFirst()
                .ifPresent(chapter -> {
                    CourseChapterReq update = new CourseChapterReq();
                    update.setId(chapter.getId());
                    update.setCourseId(req.getId());
                    update.setTitle("第一章");
                    update.setChapterNum(1);
                    update.setSelfMediaUrl(req.getVideoUrl());
                    courseChapterRepository.save(update);
                });
    }
}

