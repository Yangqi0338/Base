package com.newzkl.platform.base.biz.content.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ProjectRepository;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.domain.service.ProjectDomain;
import com.newzkl.platform.base.biz.content.model.query.ProjectQuery;
import com.newzkl.platform.base.biz.content.model.req.ProjectSaveReq;
import com.newzkl.platform.base.biz.content.model.res.ProjectDTO;
import com.newzkl.platform.base.biz.content.model.res.ProjectRes;
import com.newzkl.platform.base.biz.content.model.vo.ProjectExpandVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 项目领域服务实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class ProjectDomainImpl implements ProjectDomain {

    private final ProjectRepository projectRepository;
    private final MaterialDomain materialDomain;

    @Override
    public ProjectRes detail(Long id) {
        ProjectDTO project = projectRepository.detail(id);
        ThrowsException.isNull(project, BaseErrorCode.NODATA, "项目记录不存在");
        return toRes(project, SecurityUtils.getAccountId());
    }

    @Override
    public Page<ProjectRes> queryPage(ProjectQuery query) {
        return TransferUtils.transferPage(projectRepository.queryPage(query),
                project -> toRes(project, query.getAccountId()));
    }

    private ProjectRes toRes(ProjectDTO project, Long accountId) {
        ProjectRes result = TransferUtils.transfer(project, ProjectRes.class);
        result.setVideoList(materialDomain.listProjectVideos(project.getId()));
        result.setIsInterest(projectRepository.isInterested(accountId, project.getId()));
        result.setInterestNum(projectRepository.interestCount(project.getId()));
        return result;
    }

    private ProjectDTO projectData(ProjectSaveReq req) {
        ProjectDTO project = TransferUtils.transfer(req, ProjectDTO.class);
        project.setExpand(TransferUtils.transfer(req, ProjectExpandVO.class));
        return project;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(ProjectSaveReq req) {
        Long projectId = projectRepository.insertProject(projectData(req));
        materialDomain.addProjectVideos(SecurityUtils.getAccountId(), projectId, req.getVideoList());
        return projectId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void edit(ProjectSaveReq req) {
        Long id = req.getId();
        ThrowsException.isFalse(projectRepository.existsProject(id), BaseErrorCode.INVALID_UPDATE);
        projectRepository.updateProject(projectData(req));
        materialDomain.replaceProjectVideos(SecurityUtils.getAccountId(), id, req.getVideoList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void del(Long id) {
        projectRepository.deleteProject(id);
        materialDomain.deleteProjectVideos(id);
    }

    @Override
    public void interest(Long id, CommonEnum.YesOrNo interest) {
        Long accountId = SecurityUtils.getAccountId();
        if (accountId == null || accountId == 0) {
            return;
        }
        projectRepository.updateInterest(accountId, id, interest == CommonEnum.YesOrNo.YES);
    }
}
