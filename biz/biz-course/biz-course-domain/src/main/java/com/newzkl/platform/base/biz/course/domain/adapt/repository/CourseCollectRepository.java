package com.newzkl.platform.base.biz.course.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.course.model.learning.query.LearningCollectQuery;
import com.newzkl.platform.base.biz.course.model.learning.res.LearningCollectRes;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.util.List;

/**
 * 学习内容收藏仓储
 *
 * @author noah
 */
public interface CourseCollectRepository {

    /**
     * 按用户与内容查未删除的收藏行
     *
     * @param userId   收藏人账号ID
     * @param courseId 内容ID
     * @return 收藏记录, 不存在返回 null
     */
    LearningCollectRes getByUserIdAndCourseId(Long userId, Long courseId);

    /**
     * 按用户与内容查已删除收藏行的主键
     *
     * @param userId   收藏人账号ID
     * @param courseId 内容ID
     * @return 已删除行主键, 不存在返回 null
     */
    Long getDeletedId(Long userId, Long courseId);

    /**
     * 新增收藏行
     *
     * @param userId   收藏人账号ID
     * @param courseId 内容ID
     * @param identity 收藏身份口径
     * @return 新行主键
     */
    Long save(Long userId, Long courseId, AccountEnum.Identity identity);

    /**
     * 恢复已删除的收藏行
     *
     * @param id 收藏行主键
     * @return 是否恢复成功
     */
    boolean recover(Long id);

    /**
     * 取消收藏, 逻辑删除收藏行
     *
     * @param userId   收藏人账号ID
     * @param courseId 内容ID
     * @return 是否删除成功
     */
    boolean uncollect(Long userId, Long courseId);

    /**
     * 分页查收藏记录, 按收藏时间倒序
     *
     * @param query 查询条件
     * @return 分页结果
     */
    Page<LearningCollectRes> pageCollect(LearningCollectQuery query);

    /**
     * 按内容集合查用户未删除的收藏记录
     *
     * @param userId    收藏人账号ID
     * @param courseIdList 内容ID集合, 调用方保证非空
     * @return 收藏记录列表
     */
    List<LearningCollectRes> listByUserIdAndCourseIds(Long userId, List<Long> courseIdList);
}
