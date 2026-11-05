package com.newzkl.platform.base.biz.content.application.material.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.application.material.config.MaterialProperties;
import com.newzkl.platform.base.biz.content.application.material.service.MaterialService;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.req.MaterialEditReq;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialRes;
import com.newzkl.platform.base.biz.content.model.req.MaterialUploadReq;
import com.newzkl.platform.base.biz.content.model.res.MaterialUploadRes;
import com.newzkl.platform.base.biz.content.model.req.SpuVideoUploadReq;
import com.newzkl.platform.base.biz.content.model.req.ProjectVideoUploadReq;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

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
    public void delete(Long accountId, List<String> materialNos) {
        materialDomain.delete(accountId, materialNos);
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
