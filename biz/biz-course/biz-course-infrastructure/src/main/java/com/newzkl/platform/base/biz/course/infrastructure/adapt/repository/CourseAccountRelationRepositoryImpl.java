package com.newzkl.platform.base.biz.course.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseAccountRelationRepository;
import com.newzkl.platform.base.biz.course.infrastructure.dao.CourseAccountRelationDAO;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseAccountRelationDO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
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
        BaseLambdaQueryWrapper<CourseAccountRelationDO> wrapper = new BaseLambdaQueryWrapper<CourseAccountRelationDO>()
                .notNullEq(CourseAccountRelationDO::getCourseId, courseId)
                .notNullEq(CourseAccountRelationDO::getAccountId, accountId)
                .notNullEq(CourseAccountRelationDO::getIdentity, SecurityUtils.getIdentity());
        return courseAccountRelationDAO.selectCount(wrapper) > 0;
    }

    @Override
    public List<Long> findOwnedCourseIds(Long accountId, List<Long> courseIds) {
        if (courseIds == null || courseIds.isEmpty()) {
            return Collections.emptyList();
        }
        BaseLambdaQueryWrapper<CourseAccountRelationDO> wrapper = new BaseLambdaQueryWrapper<CourseAccountRelationDO>()
                .notNullEq(CourseAccountRelationDO::getAccountId, accountId)
                .notNullEq(CourseAccountRelationDO::getIdentity, SecurityUtils.getIdentity())
                .notEmptyIn(CourseAccountRelationDO::getCourseId, courseIds);
        return courseAccountRelationDAO.selectList(wrapper)
                .stream()
                .map(CourseAccountRelationDO::getCourseId)
                .distinct()
                .toList();
    }

    @Override
    public List<Long> findAllOwnedCourseIds(Long accountId) {
        BaseLambdaQueryWrapper<CourseAccountRelationDO> wrapper = new BaseLambdaQueryWrapper<CourseAccountRelationDO>()
                .notNullEq(CourseAccountRelationDO::getAccountId, accountId)
                .notNullEq(CourseAccountRelationDO::getIdentity, SecurityUtils.getIdentity());
        return courseAccountRelationDAO.selectList(wrapper)
                .stream()
                .map(CourseAccountRelationDO::getCourseId)
                .distinct()
                .toList();
    }

    @Override
    public void insert(Long courseId, Long accountId, String courseNo) {
        CourseAccountRelationDO entity = new CourseAccountRelationDO();
        entity.setCourseId(courseId);
        entity.setAccountId(accountId);
        entity.setIdentity(SecurityUtils.getIdentity());
        entity.setCourseNo(courseNo);
        courseAccountRelationDAO.insert(entity);
    }
}
