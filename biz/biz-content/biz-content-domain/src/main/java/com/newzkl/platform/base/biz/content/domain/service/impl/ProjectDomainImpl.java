package com.newzkl.platform.base.biz.content.domain.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.ProjectRepository;
import com.newzkl.platform.base.biz.content.domain.service.ProjectDomain;
import com.newzkl.platform.base.biz.content.model.project.query.ProjectQuery;
import com.newzkl.platform.base.biz.content.model.project.req.ProjectSaveReq;
import com.newzkl.platform.base.biz.content.model.project.res.ProjectListRes;
import com.newzkl.platform.base.biz.content.model.project.res.ProjectRes;
import com.newzkl.platform.base.biz.content.model.project.res.ProjectVideoRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 项目领域服务实现
 *
 * <p>迁移说明: 源实现在 domain 层直接调 {@code SecurityUtils.getAccountId()} 取当前登录人,
 * 此处保持同一取值位置, 避免把当前登录态渗进 model。</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class ProjectDomainImpl implements ProjectDomain {

    private final ProjectRepository projectRepository;

    @Override
    public ProjectRes detail(Long id) {
        ProjectRes projectRes = projectRepository.detail(SecurityUtils.getAccountId(), id);
        ThrowsException.isNull(projectRes, BaseErrorCode.NODATA, "项目");
        List<ProjectVideoRes> videoList = projectRepository.queryProjectVideos(id);
        projectRes.setVideoList(videoList);
        return projectRes;
    }

    @Override
    public List<ProjectListRes> queryList(ProjectQuery query) {
        return projectRepository.queryList(query);
    }

    @Override
    public Page<ProjectListRes> queryPage(ProjectQuery query) {
        return projectRepository.queryPage(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long add(ProjectSaveReq req) {
        Long projectId = projectRepository.insertProject(req);
        projectRepository.insertProjectVideos(req, projectId);
        return projectId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void edit(ProjectSaveReq req) {
        Long id = req.getId();
        if (!projectRepository.existsProject(id)) {
            throw new PlatformException(BaseErrorCode.INVALID_UPDATE);
        }
        projectRepository.updateProject(req);
        // videoList 为 null 表示不改动视频 (新上传入口已单独维护关联); 空列表表示清空
        if (req.getVideoList() != null) {
            projectRepository.replaceProjectVideos(req, id);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void del(Long id) {
        projectRepository.deleteProject(id);
        projectRepository.deleteProjectVideos(id);
    }

    @Override
    public void interest(Long id, Integer interest) {
        projectRepository.interest(SecurityUtils.getAccountId(), id, interest);
    }
}
