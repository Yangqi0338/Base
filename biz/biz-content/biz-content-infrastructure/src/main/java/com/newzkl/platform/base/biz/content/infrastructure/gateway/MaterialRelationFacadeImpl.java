package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.material.MaterialDomain;
import com.newzkl.platform.base.biz.content.facade.MaterialRelationFacade;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuIdsRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoBindRpcCommand;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoRelationsRpcCommand;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 素材关联跨域服务实现
 *
 * <p>读取时组装关联与素材，营销视频写入由素材领域服务处理</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class MaterialRelationFacadeImpl implements MaterialRelationFacade {

    private final MaterialRelationRepository materialRelationRepository;
    private final MaterialRepository materialRepository;
    private final MaterialDomain materialDomain;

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
        List<MaterialRelationDTO> relations = materialRelationRepository
                .listByBiz(MaterialEnum.BizType.SPU_VIDEO, query.getSpuId());
        if (relations.isEmpty()) {
            return List.of();
        }
        List<Long> materialIds = relations.stream()
                .map(MaterialRelationDTO::getMaterialId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, MaterialDTO> materialMap = materialRepository.listByIds(materialIds).stream()
                .collect(Collectors.toMap(MaterialDTO::getId, Function.identity(), (left, right) -> left));
        return relations.stream()
                .map(relation -> toVideoVO(relation, materialMap.get(relation.getMaterialId())))
                .filter(Objects::nonNull)
                .toList();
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

    /**
     * 关联与素材组合成跨域视频视图
     *
     * @param relation 关联
     * @param material 素材, 缺失时返回 null
     * @return 视频视图
     */
    private MaterialVideoVO toVideoVO(MaterialRelationDTO relation, MaterialDTO material) {
        if (material == null) {
            return null;
        }
        MaterialVideoVO video = new MaterialVideoVO();
        video.setId(material.getId());
        video.setMaterialNo(material.getMaterialNo());
        video.setName(material.getName());
        video.setUrl(material.getUrl());
        video.setCoverUrl(material.getCoverUrl());
        video.setDurationMs(material.getDurationMs());
        video.setSort(relation.getSort());
        return video;
    }
}
