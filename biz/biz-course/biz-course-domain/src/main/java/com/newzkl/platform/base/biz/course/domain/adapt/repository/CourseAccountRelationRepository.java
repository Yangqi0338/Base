package com.newzkl.platform.base.biz.course.domain.adapt.repository;

import java.util.List;

/**
 * 课程-用户拥有关系仓储接口
 *
 * @author KC
 */
public interface CourseAccountRelationRepository {

    /**
     * 检查用户是否拥有某课程
     *
     * @param courseId 课程ID
     * @param accountId 账号ID
     * @return true=已拥有
     */
    boolean existsByCourseIdAndAccountId(Long courseId, Long accountId);

    /**
     * 批量检查用户拥有的课程ID列表
     *
     * @param accountId 账号ID
     * @param courseIds 课程ID列表
     * @return 用户拥有的课程ID子集
     */
    List<Long> findOwnedCourseIds(Long accountId, List<Long> courseIds);

    /**
     * 用户拥有的全部课程ID (分页查询用)
     *
     * @param accountId 账号ID
     * @return 课程ID列表
     */
    List<Long> findAllOwnedCourseIds(Long accountId);

    /**
     * 新增拥有关系
     *
     * @param courseId 课程ID
     * @param accountId 账号ID
     * @param courseNo 课程编号 (冗余)
     */
    void insert(Long courseId, Long accountId, String courseNo);
}
