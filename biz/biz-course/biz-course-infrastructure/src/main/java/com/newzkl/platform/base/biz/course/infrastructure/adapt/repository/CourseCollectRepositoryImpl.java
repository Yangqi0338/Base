package com.newzkl.platform.base.biz.course.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.domain.adapt.repository.CourseCollectRepository;
import com.newzkl.platform.base.biz.course.infrastructure.dao.CourseCollectDAO;
import com.newzkl.platform.base.biz.course.infrastructure.entity.CourseCollectDO;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCollectQuery;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningCollectRes;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * 学习内容收藏仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CourseCollectRepositoryImpl extends RepositorySupport implements CourseCollectRepository {

    private final CourseCollectDAO courseCollectDAO;

    @Override
    public LearningCollectRes getByUserIdAndCourseId(Long userId, Long courseId) {
        if (userId == null || courseId == null) {
            return null;
        }
        CourseCollectDO collectDO = getOne(courseCollectDAO, eqUserCourse(userId, courseId));
        return toRes(collectDO);
    }

    @Override
    public Long getDeletedId(Long userId, Long courseId) {
        if (userId == null || courseId == null) {
            return null;
        }
        return courseCollectDAO.selectDeletedId(userId, courseId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(Long userId, Long courseId, AccountEnum.Identity identity) {
        CourseCollectDO collectDO = new CourseCollectDO();
        collectDO.setUserId(userId);
        collectDO.setCourseId(courseId);
        collectDO.setIdentity(identity);
        courseCollectDAO.insert(collectDO);
        return collectDO.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean recover(Long id) {
        return recoverDeleteById(id, CourseCollectDO.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean uncollect(Long userId, Long courseId) {
        return courseCollectDAO.delete(eqUserCourse(userId, courseId)) > 0;
    }

    @Override
    public Page<LearningCollectRes> pageCollect(LearningCollectQuery query) {
        Page<CourseCollectDO> page = courseCollectDAO.selectPage(
                RepositorySupport.page(query), courseCollectDAO.getLw(query));
        return TransferUtils.transferPage(page, this::toRes);
    }

    @Override
    public List<LearningCollectRes> listByUserIdAndCourseIds(Long userId, List<Long> courseIdList) {
        if (userId == null || courseIdList == null || courseIdList.isEmpty()) {
            return Collections.emptyList();
        }
        BaseLambdaQueryWrapper<CourseCollectDO> wrapper = eqUserCourse(userId, null)
                .notEmptyIn(CourseCollectDO::getCourseId, courseIdList);
        return TransferUtils.transfers(courseCollectDAO.selectList(wrapper), this::toRes);
    }

    /**
     * 构建用户与内容等值条件
     *
     * @param userId   收藏人账号ID
     * @param courseId 内容ID, 为空不追加
     * @return 查询条件包装
     */
    private BaseLambdaQueryWrapper<CourseCollectDO> eqUserCourse(Long userId, Long courseId) {
        BaseLambdaQueryWrapper<CourseCollectDO> wrapper = new BaseLambdaQueryWrapper<CourseCollectDO>()
                .notNullEq(CourseCollectDO::getUserId, userId);
        if (courseId != null) {
            wrapper.notNullEq(CourseCollectDO::getCourseId, courseId);
        }
        return wrapper;
    }

    /**
     * DO 转 Res, 收藏时间取创建时间
     *
     * @param collectDO 收藏数据对象
     * @return 收藏记录, 入参为空返回 null
     */
    private LearningCollectRes toRes(CourseCollectDO collectDO) {
        if (collectDO == null) {
            return null;
        }
        LearningCollectRes res = new LearningCollectRes();
        res.setId(collectDO.getId());
        res.setUserId(collectDO.getUserId());
        res.setCourseId(collectDO.getCourseId());
        res.setIdentity(collectDO.getIdentity());
        res.setCollectTime(collectDO.getCreateTime());
        return res;
    }
}
