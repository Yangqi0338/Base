package com.newzkl.platform.base.biz.course.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseCategoryRepository;
import com.newzkl.platform.base.biz.course.infrastructure.dao.CourseCategoryDAO;
import com.newzkl.platform.base.biz.course.infrastructure.dao.CourseDAO;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseCategoryDO;
import com.newzkl.platform.base.biz.course.model.category.query.CourseCategoryQuery;
import com.newzkl.platform.base.biz.course.model.category.req.CourseCategoryReq;
import com.newzkl.platform.base.biz.course.model.category.res.CourseCategoryRes;
import com.newzkl.platform.base.biz.course.model.course.query.CourseQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 课程分类仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class CourseCategoryRepositoryImpl extends RepositorySupport implements CourseCategoryRepository {
    private final CourseCategoryDAO courseCategoryDAO;

    private final CourseDAO courseDAO;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(CourseCategoryReq req) {
        CourseCategoryDO categoryDO = TransferUtils.transfer(req, CourseCategoryDO::new);
        // 从 req 获取 identity，req 内置默认值 CHANNEL，学习侧调用时会传 PLATFORM
        AccountEnum.Identity identity = req.getIdentity();
        if (identity != null) {
            categoryDO.setIdentity(identity);
        }
        courseCategoryDAO.insertOrUpdate(categoryDO);
        return categoryDO.getId();
    }

    @Override
    public CourseCategoryRes detail(Long id, List<AccountEnum.Identity> identities) {
        if (id == null) {
            return null;
        }
        // 走 getLw 附带身份口径, 跨域 ID 传入时返回 null(记录不存在)
        CourseCategoryQuery query = new CourseCategoryQuery();
        query.setIdList(List.of(id));
        query.setIdentityList(identities);
        return TransferUtils.transfer(getOne(courseCategoryDAO, courseCategoryDAO.getLw(query)),
                CourseCategoryRes::new);
    }

    @Override
    public Page<CourseCategoryRes> pageList(CourseCategoryQuery query) {
        Page<CourseCategoryDO> page = courseCategoryDAO.selectPage(RepositorySupport.page(query), courseCategoryDAO.getLw(query));
        return TransferUtils.transferPage(page, CourseCategoryRes::new);
    }

    @Override
    public List<CourseCategoryRes> listAllEnabled() {
        CourseCategoryQuery query = new CourseCategoryQuery();
        query.setIsEnabled(1);
        return TransferUtils.transfers(courseCategoryDAO.selectList(courseCategoryDAO.getLw(query)),
                CourseCategoryRes::new);
    }

    @Override
    public List<CourseCategoryRes> listEnabledByIdentities(List<AccountEnum.Identity> identities) {
        CourseCategoryQuery query = new CourseCategoryQuery();
        query.setIsEnabled(1);
        query.setIdentityList(identities);
        return TransferUtils.transfers(courseCategoryDAO.selectList(courseCategoryDAO.getLw(query)),
                CourseCategoryRes::new);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateEnabled(Long id, CommonEnum.YesOrNo isEnabled) {
        CourseCategoryDO categoryDO = new CourseCategoryDO();
        categoryDO.setId(id);
        categoryDO.setIsEnabled(isEnabled);
        return courseCategoryDAO.updateById(categoryDO) > 0;
    }

    @Override
    public boolean existsByName(String categoryName, Long excludeId, List<AccountEnum.Identity> identities) {
        if (categoryName == null || categoryName.isBlank()) {
            return false;
        }
        CourseCategoryQuery query = new CourseCategoryQuery();
        query.setCategoryNameEq(categoryName);
        query.setNotId(excludeId);
        query.setIdentityList(identities);
        return courseCategoryDAO.selectCount(courseCategoryDAO.getLw(query)) > 0;
    }

    @Override
    public long countEnabledCourseRef(Long categoryId, List<AccountEnum.Identity> identities) {
        // 内容表 identity 为单值: 渠道组计课程(identity=CHANNEL), 平台组计学习内容(内容身份恒写 PLATFORM)
        CourseQuery courseQuery = new CourseQuery();
        courseQuery.setCategoryId(categoryId);
        courseQuery.setIsEnabled(CommonEnum.YesOrNo.YES);
        courseQuery.setIdentity(identities != null && identities.contains(AccountEnum.Identity.CHANNEL)
                ? AccountEnum.Identity.CHANNEL : AccountEnum.Identity.PLATFORM);
        return courseDAO.selectCount(courseDAO.getLw(courseQuery));
    }

    @Override
    public boolean delete(List<Long> idList) {
        return courseCategoryDAO.deleteByIds(idList) > 0;
    }

    @Override
    public boolean recover(Long id) {
        return recoverDeleteById(id, CourseCategoryDO.class);
    }
}
