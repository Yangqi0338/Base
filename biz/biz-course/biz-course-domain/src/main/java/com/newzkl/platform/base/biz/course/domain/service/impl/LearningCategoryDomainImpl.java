package com.newzkl.platform.base.biz.course.domain.service.impl;

import cn.hutool.core.bean.copier.CopyOptions;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseCategoryRepository;
import com.newzkl.platform.base.biz.course.domain.service.LearningCategoryDomain;
import com.newzkl.platform.base.biz.course.model.category.query.CourseCategoryQuery;
import com.newzkl.platform.base.biz.course.model.category.req.CourseCategoryReq;
import com.newzkl.platform.base.biz.course.model.category.res.CourseCategoryRes;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCategoryQuery;
import com.newzkl.platform.base.biz.course.model.learning.req.LearningCategoryReq;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningCategoryRes;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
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
 * <p>数据层复用课程分类仓储, 入出参在本服务内与课程分类模型互转</p>
 *
 * @author noah
 */
@Service
@RequiredArgsConstructor
public class LearningCategoryDomainImpl implements LearningCategoryDomain {

    private final CourseCategoryRepository courseCategoryRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LearningCategoryRes addCategory(LearningCategoryReq req) {
        CourseCategoryReq category = toCategoryReq(req);
        ThrowsException.isTrue(courseCategoryRepository.existsByName(category.getCategoryName(), null, CourseCategoryRepository.LEARNING_IDENTITIES), BaseErrorCode.EXIST_DATA, "分类名称");
        category.setCategoryCode(BusinessCodeUtil.generate(BusinessType.COURSE_CATEGORY));
        // 平台管理员/平台员工均属学习中心口径, 落库保留实际身份(1/2), 读取按平台组集合匹配
        category.setIdentity(currentIdentity());
        return getCategoryById(courseCategoryRepository.save(category));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LearningCategoryRes editCategory(LearningCategoryReq req) {
        getCategoryById(req.getId());
        CourseCategoryReq category = toCategoryReq(req);
        ThrowsException.isTrue(courseCategoryRepository.existsByName(category.getCategoryName(), req.getId(), CourseCategoryRepository.LEARNING_IDENTITIES), BaseErrorCode.EXIST_DATA, "分类名称");
        category.setIdentity(currentIdentity());
        courseCategoryRepository.save(category);
        return getCategoryById(req.getId());
    }

    @Override
    public boolean changeCategoryEnable(Long id, boolean enable) {
        getCategoryById(id);
        return courseCategoryRepository.updateEnabled(id, enable ? CommonEnum.YesOrNo.YES : CommonEnum.YesOrNo.NO);
    }

    @Override
    public LearningCategoryRes getCategoryById(Long id) {
        CourseCategoryRes res = courseCategoryRepository.detail(id, CourseCategoryRepository.LEARNING_IDENTITIES);
        ThrowsException.isNull(res, BaseErrorCode.NODATA, "学习分类记录不存在");
        return toCategoryRes(res);
    }

    @Override
    public IPage<LearningCategoryRes> pageCategory(LearningCategoryQuery query) {
        CourseCategoryQuery categoryQuery = new CourseCategoryQuery();
        categoryQuery.reset(query);
        categoryQuery.setIdentityList(CourseCategoryRepository.LEARNING_IDENTITIES);
        return courseCategoryRepository.pageList(categoryQuery).convert(this::toCategoryRes);
    }

    @Override
    public List<LearningCategoryRes> listCategoryEnabled() {
        return courseCategoryRepository.listAllEnabled().stream().map(this::toCategoryRes).toList();
    }

    @Override
    public List<LearningCategoryRes> listCategoryVisible() {
        return courseCategoryRepository.listEnabledByIdentities(CourseCategoryRepository.LEARNING_IDENTITIES)
                .stream().map(this::toCategoryRes).toList();
    }

    @Override
    public boolean deleteCategory(Long id) {
        getCategoryById(id);
        ThrowsException.isTrue(courseCategoryRepository.countEnabledCourseRef(id, CourseCategoryRepository.LEARNING_IDENTITIES) > 0, BaseErrorCode.CUSTOM, "分类已被上架内容引用, 无法删除");
        return courseCategoryRepository.delete(List.of(id));
    }

    /**
     * 学习分类入参转课程分类入参
     *
     * @param req 学习分类入参
     * @return 课程分类入参
     */
    private CourseCategoryReq toCategoryReq(LearningCategoryReq req) {
        return TransferUtils.transfer(req, CourseCategoryReq::new, null, new CopyOptions().ignoreNullValue());
    }

    /**
     * 课程分类出参转学习分类出参
     *
     * @param res 课程分类出参
     * @return 学习分类出参
     */
    private LearningCategoryRes toCategoryRes(CourseCategoryRes res) {
        return TransferUtils.transfer(res, LearningCategoryRes::new, null, new CopyOptions().ignoreNullValue());
    }

    private AccountEnum.Identity currentIdentity() {
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        ThrowsException.isNull(identity, BaseErrorCode.NO_AUTH, "当前登录身份无效");
        return identity;
    }
}
