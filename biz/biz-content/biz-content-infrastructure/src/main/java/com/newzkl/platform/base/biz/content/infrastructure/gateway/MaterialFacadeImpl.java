package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialFileApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.facade.MaterialFacade;
import com.newzkl.platform.base.biz.content.facade.model.*;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialFileMeta;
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
        return materialDomain.prepareSpuVideo(command.getAccountId(), command.getMaterialId(), command.getUrl());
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
        return materialRelationRepository
                .listByBizIds(MaterialEnum.BizType.SPU_VIDEO, query.getSpuIdList()).stream()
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
        return materialRepository.existsSourceBizNos(query.getAccountId(), query.getSourceBizNos());
    }

    @Override
    public void importAiSpuVideo(MaterialAiVideoImportRpcCommand command) {
        materialDomain.importAiSpuVideo(command.getAccountId(), command.getSpuId(), command.getTaskNo(),
                command.getUrl(), command.getDurationMs());
    }
}
