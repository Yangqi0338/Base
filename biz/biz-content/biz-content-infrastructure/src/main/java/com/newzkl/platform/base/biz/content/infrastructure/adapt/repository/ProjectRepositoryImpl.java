package com.newzkl.platform.base.biz.content.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ProjectRepository;
import com.newzkl.platform.base.biz.content.infrastructure.dao.ProjectDAO;
import com.newzkl.platform.base.biz.content.infrastructure.entity.ProjectDO;
import com.newzkl.platform.base.biz.content.model.query.ProjectQuery;
import com.newzkl.platform.base.biz.content.model.res.ProjectDTO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.redis.RedisEnum;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;


/**
 * 项目仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class ProjectRepositoryImpl extends RepositorySupport implements ProjectRepository {

    private final ProjectDAO projectDAO;

    @Override
    public ProjectDTO detail(Long id) {
        ProjectDO projectDO = projectDAO.selectById(id);
        return TransferUtils.transfer(projectDO, ProjectDTO.class);
    }

    @Override
    public Page<ProjectDTO> queryPage(ProjectQuery query) {
        Page<ProjectDO> page = projectDAO.selectPage(RepositorySupport.page(query), projectDAO.getLw(query));
        return TransferUtils.transferPage(page, ProjectDTO.class);
    }

    @Override
    public Long insertProject(ProjectDTO project) {
        ProjectDO projectDO = TransferUtils.transfer(project, ProjectDO.class);
        projectDO.preInsert();
        projectDAO.insert(projectDO);
        return projectDO.getId();
    }

    @Override
    public boolean existsProject(Long id) {
        ProjectQuery query = new ProjectQuery();
        query.setId(id);
        return projectDAO.exists(projectDAO.getLw(query));
    }

    @Override
    public void updateProject(ProjectDTO project) {
        ProjectDO projectDO = TransferUtils.transfer(project, ProjectDO.class);
        projectDAO.updateById(projectDO);
    }

    @Override
    public void deleteProject(Long id) {
        projectDAO.deleteById(id);
    }

    @Override
    public boolean isInterested(Long accountId, Long projectId) {
        return accountId != null && RedisUtil.sContains(
                RedisEnum.Key.INTEREST_PROJECT.getCode(accountId), projectId);
    }

    @Override
    public int interestCount(Long projectId) {
        return (int) RedisUtil.numGet(RedisEnum.Key.PROJECT_INTEREST_NUM.getCode(projectId));
    }

    @Override
    public void updateInterest(Long accountId, Long projectId, boolean interested) {
        String interestKey = RedisEnum.Key.INTEREST_PROJECT.getCode(accountId);
        String countKey = RedisEnum.Key.PROJECT_INTEREST_NUM.getCode(projectId);
        if (interested) {
            if (RedisUtil.sAdd(interestKey, projectId)) {
                RedisUtil.incrBy(countKey);
            }
        } else if (RedisUtil.sRem(interestKey, projectId)) {
            RedisUtil.decrBy(countKey);
        }
    }

}
