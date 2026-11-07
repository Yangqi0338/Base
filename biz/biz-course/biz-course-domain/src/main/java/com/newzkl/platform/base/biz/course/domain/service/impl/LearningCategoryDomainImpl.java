package com.newzkl.platform.base.biz.course.domain.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseCategoryRepository;
import com.newzkl.platform.base.biz.course.domain.service.LearningCategoryDomain;
import com.newzkl.platform.base.biz.course.model.category.query.CourseCategoryQuery;
import com.newzkl.platform.base.biz.course.model.category.req.CourseCategoryReq;
import com.newzkl.platform.base.biz.course.model.category.res.CourseCategoryRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 学习分类领域服务实现, 身份取当前登录人
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class LearningCategoryDomainImpl implements LearningCategoryDomain {

    private final CourseCategoryRepository courseCategoryRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseCategoryRes addCategory(CourseCategoryReq req) {
        ThrowsException.isTrue(courseCategoryRepository.existsByName(req.getCategoryName(), null, currentIdentity()), BaseErrorCode.EXIST_DATA, "分类名称");
        req.setCategoryCode(BusinessCodeUtil.generate(BusinessType.COURSE_CATEGORY));
        req.setIdentity(currentIdentity());
        return getCategoryById(courseCategoryRepository.save(req));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CourseCategoryRes editCategory(CourseCategoryReq req) {
        getCategoryById(req.getId());
        ThrowsException.isTrue(courseCategoryRepository.existsByName(req.getCategoryName(), req.getId(), currentIdentity()), BaseErrorCode.EXIST_DATA, "分类名称");
        req.setIdentity(currentIdentity());
        courseCategoryRepository.save(req);
        return getCategoryById(req.getId());
    }

    @Override
    public boolean changeCategoryEnable(Long id, boolean enable) {
        return setCategoryEnabled(id, enable ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO);
    }

    @Override
    public CourseCategoryRes getCategoryById(Long id) {
        CourseCategoryRes res = courseCategoryRepository.detail(id, currentIdentity());
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "学习分类记录不存在");
        return res;
    }

    @Override
    public IPage<CourseCategoryRes> pageCategory(CourseCategoryQuery query) {
        query.setIdentity(currentIdentity());
        return courseCategoryRepository.pageList(query);
    }

    @Override
    public List<CourseCategoryRes> listCategoryEnabled() {
        return courseCategoryRepository.listAllEnabled();
    }

    @Override
    public boolean deleteCategory(Long id) {
        getCategoryById(id);
        ThrowsException.isTrue(courseCategoryRepository.countEnabledCourseRef(id, currentIdentity()) > 0, BaseErrorCode.CUSTOM, "分类已被上架内容引用, 无法删除");
        return courseCategoryRepository.delete(List.of(id));
    }

    private AccountEnum.Identity currentIdentity() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        ThrowsException.isNull(identity, BaseErrorCode.NO_AUTH, "当前登录身份无效");
        return identity;
    }

    private boolean setCategoryEnabled(Long id, CommonEnum.YesOrNo isEnabled) {
        getCategoryById(id);
        return courseCategoryRepository.updateEnabled(id, isEnabled);
    }
}
