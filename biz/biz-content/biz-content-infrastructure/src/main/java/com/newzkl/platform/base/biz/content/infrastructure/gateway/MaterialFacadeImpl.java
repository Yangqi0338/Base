package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.facade.MaterialFacade;
import com.newzkl.platform.base.biz.content.facade.model.*;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialFileMeta;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.biz.content.model.query.MaterialRelationQuery;
import com.newzkl.platform.base.biz.content.model.res.MaterialBizRes;
import com.newzkl.platform.base.biz.content.model.res.SpuSimpleVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 素材关联跨域服务实现
 *
 * <p>读取时组装关联与素材，营销视频写入由素材领域服务处理</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class MaterialFacadeImpl implements MaterialFacade {

    private final MaterialRelationRepository materialRelationRepository;
    private final MaterialRepository materialRepository;
    private final MaterialDomain materialDomain;
    private final MaterialFileApi materialFileApi;

    @Override
    public MaterialVideoVO prepareSpuVideo(MaterialSpuVideoBindRpcCommand command) {
        return materialDomain.copyOrCreateVideo(command.getAccountId(), MaterialEnum.BizType.SPU_VIDEO,
                command.getMaterialId(), command.getUrl());
    }

    @Override
    public void appendSpuVideoRelations(MaterialSpuVideoRelationsRpcCommand command) {
        materialDomain.appendSpuVideoRelations(command.getAccountId(), command.getSpuId(), command.getMaterialIds());
    }

    @Override
    public List<MaterialVideoVO> listSpuVideos(MaterialSpuVideoRpcQuery query) {
        return materialDomain.listSpuVideos(query.getSpuId());
    }

    @Override
    public List<Long> spuIdsWithVideos(MaterialSpuIdsRpcQuery query) {
        if (query.getSpuIdList() == null || query.getSpuIdList().isEmpty()) {
            return List.of();
        }
        MaterialRelationQuery relationQuery = new MaterialRelationQuery();
        relationQuery.setBizType(MaterialEnum.BizType.SPU_VIDEO);
        relationQuery.setBizIds(query.getSpuIdList());
        return materialRelationRepository.list(relationQuery).stream()
                .map(MaterialRelationDTO::getBizId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    @Override
    public MaterialFileVO verify(MaterialFileRpcQuery query) {
        String url = query.getUrl();
        MaterialFileMeta meta = materialFileApi.verify(url);
        return new MaterialFileVO(meta.getKey(), meta.getSizeBytes(), meta.getFormat());
    }

    @Override
    public List<String> registeredSourceBizNos(MaterialFileRpcQuery1 query) {
        MaterialQuery materialQuery = new MaterialQuery();
        materialQuery.setAccountId(query.getAccountId());
        materialQuery.setSourceBizNos(query.getSourceBizNos());
        return materialRepository.list(materialQuery).stream()
                .map(MaterialDTO::getSourceBizNo).filter(Objects::nonNull).distinct().toList();
    }

    @Override
    public void passSpuVideos(MaterialAuditReq command) {
        materialDomain.passSpuVideos(command.getSpuId());
    }

    @Override
    public Page<MaterialBusinessItemRpcVO> businessPage(MaterialBusinessPageRpcQuery query) {
        MaterialQuery materialQuery = TransferUtils.transfer(query, MaterialQuery.class);
        materialQuery.setAccountId(query.getSupplierId());
        Page<MaterialBizRes> source = materialDomain.businessPage(query.getSupplierId(), materialQuery);
        return TransferUtils.transferPage(source, item -> {
            MaterialBusinessItemRpcVO target = TransferUtils.transfer(item, MaterialBusinessItemRpcVO.class);
            SpuSimpleRpcVO spu = new SpuSimpleRpcVO();
            SpuSimpleVO sourceSpu = item.getSpu();
            if (sourceSpu != null) {
                spu.setId(sourceSpu.getId());
                spu.setCode(sourceSpu.getCode());
                spu.setName(sourceSpu.getName());
                spu.setImg(sourceSpu.getImg());
            }
            target.setSpu(spu);
            return target;
        });
    }

    @Override
    public void importAiSpuVideo(MaterialAiVideoImportRpcCommand command) {
        materialDomain.importAiSpuVideo(command.getAccountId(), command.getSpuId(), command.getTaskNo(),
                command.getUrl(), command.getDurationMs());
    }
}
