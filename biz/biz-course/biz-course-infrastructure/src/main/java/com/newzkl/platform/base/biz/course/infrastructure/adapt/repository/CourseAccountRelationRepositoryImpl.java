package com.newzkl.platform.base.biz.course.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseAccountRelationRepository;
import com.newzkl.platform.base.biz.course.infrastructure.dao.CourseAccountRelationDAO;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseAccountRelationDO;
import com.newzkl.platform.base.biz.course.model.course.query.CourseAccountRelationQuery;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * 课程-用户拥有关系仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class CourseAccountRelationRepositoryImpl extends RepositorySupport implements CourseAccountRelationRepository {

    private final CourseAccountRelationDAO courseAccountRelationDAO;

    @Override
    public boolean existsByCourseIdAndAccountId(Long courseId, Long accountId) {
        CourseAccountRelationQuery query = new CourseAccountRelationQuery();
        query.setCourseId(courseId);
        query.setAccountId(accountId);
        query.setIdentity(SecurityUtils.getIdentity());
        return courseAccountRelationDAO.selectCount(courseAccountRelationDAO.getLw(query)) > 0;
    }

    @Override
    public List<Long> findOwnedCourseIds(Long accountId, List<Long> courseIds) {
        if (courseIds == null || courseIds.isEmpty()) {
            return Collections.emptyList();
        }
        CourseAccountRelationQuery query = new CourseAccountRelationQuery();
        query.setAccountId(accountId);
        query.setIdentity(SecurityUtils.getIdentity());
        query.setCourseIds(courseIds);
        return listOneField(courseAccountRelationDAO, courseAccountRelationDAO.getLw(query),
                CourseAccountRelationDO::getCourseId);
    }

    @Override
    public List<Long> findAllOwnedCourseIds(Long accountId) {
        CourseAccountRelationQuery query = new CourseAccountRelationQuery();
        query.setAccountId(accountId);
        query.setIdentity(SecurityUtils.getIdentity());
        return listOneField(courseAccountRelationDAO, courseAccountRelationDAO.getLw(query),
                CourseAccountRelationDO::getCourseId);
    }

    @Override
    public void insert(Long courseId, Long accountId, String courseNo, AccountEnum.Identity identity) {
        CourseAccountRelationDO entity = new CourseAccountRelationDO();
        entity.setCourseId(courseId);
        entity.setAccountId(accountId);
        // 身份由调用方传入: 支付回调链路无登录态, 须取支付单下单身份
        entity.setIdentity(identity);
        entity.setCourseNo(courseNo);
        courseAccountRelationDAO.insert(entity);
    }
}
