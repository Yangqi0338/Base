package com.newzkl.platform.base.biz.content.application.material.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.application.material.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.application.material.service.MaterialService;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.model.material.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.material.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialMediaType;
import com.newzkl.platform.base.biz.content.model.material.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.material.MaterialRes;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.material.MaterialUploadRes;
import com.newzkl.platform.base.biz.content.model.material.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.project.req.ProjectVideoUploadReq;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 素材库用例实现
 *
 * <p>应用层只负责把平台配置装配为限制参数并编排用例, 业务规则下沉 {@link MaterialDomain}</p>
 *
 * @author Reach
 */
@Service
@RequiredArgsConstructor
public class MaterialServiceImpl implements MaterialService {

    private final MaterialDomain materialDomain;
    private final MaterialProperties materialProperties;

    @Override
    public MaterialUploadRes upload(Long accountId, MaterialUploadReq req) {
        return materialDomain.upload(accountId, req, materialProperties.toLimits());
    }

    @Override
    public MaterialUploadRes uploadSpuVideo(Long accountId, SpuVideoUploadReq req) {
        return materialDomain.uploadSpuVideo(accountId, req, materialProperties.toLimits());
    }

    @Override
    public MaterialUploadRes uploadProjectVideo(Long accountId, ProjectVideoUploadReq req) {
        return materialDomain.uploadProjectVideo(accountId, req, materialProperties.toLimits());
    }

    @Override
    public Page<MaterialRes> page(Long accountId, MaterialQuery query) {
        return materialDomain.page(accountId, query);
    }

    @Override
    public Page<MaterialBizRes> businessPage(Long accountId, MaterialQuery query) {
        return materialDomain.businessPage(accountId, query);
    }

    @Override
    public void delete(Long accountId, String materialNo) {
        materialDomain.delete(accountId, materialNo);
    }

    @Override
    public MaterialRes detail(Long accountId, String materialNo) {
        return materialDomain.detail(accountId, materialNo);
    }

    @Override
    public void edit(Long accountId, MaterialEditReq req) {
        materialDomain.edit(accountId, req, materialProperties.toLimits());
    }
}
