package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.model.query.ProjectQuery;
import com.newzkl.platform.base.biz.content.model.res.ProjectDTO;


/**
 * 项目仓储端口
 *
 * @author KC
 */
public interface ProjectRepository {

    /**
     * 项目详情
     *
     * @param id        项目主键
     * @return 项目详情, 不存在时返回 null
     */
    ProjectDTO detail(Long id);

    /**
     * 项目分页
     *
     * @param query 查询条件
     * @return 项目分页, 永不为 null
     */
    Page<ProjectDTO> queryPage(ProjectQuery query);

    /**
     * 新增项目
     *
     * @param project 项目数据
     * @return 新增项目主键
     */
    Long insertProject(ProjectDTO project);

    /**
     * 判断项目是否存在
     *
     * @param id 项目主键
     * @return 存在返回 true
     */
    boolean existsProject(Long id);

    /**
     * 更新项目
     *
     * @param project 项目数据, id 必填
     */
    void updateProject(ProjectDTO project);

    /**
     * 删除项目
     *
     * @param id 项目主键
     */
    void deleteProject(Long id);

    /**
     * 查询账号是否意向该项目
     *
     * @param accountId 账号 ID，为空时返回 false
     * @param projectId 项目 ID
     * @return 是否已意向
     */
    boolean isInterested(Long accountId, Long projectId);

    /**
     * 查询项目意向人数
     *
     * @param projectId 项目 ID
     * @return 意向人数
     */
    int interestCount(Long projectId);

    /**
     * 保存账号的项目意向并同步意向人数
     *
     * @param accountId 账号 ID
     * @param projectId 项目 ID
     * @param interested 是否意向
     */
    void updateInterest(Long accountId, Long projectId, boolean interested);

}
