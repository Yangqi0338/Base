package com.newzkl.platform.base.biz.content.infrastructure.gateway;

import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.domain.material.MaterialRelationDomain;
import com.newzkl.platform.base.biz.content.facade.MaterialRelationFacade;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuIdsRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialSpuVideoSyncRpcReq;
import com.newzkl.platform.base.biz.content.facade.model.MaterialVideoVO;
import com.newzkl.platform.base.biz.content.model.material.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.material.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.material.MaterialRelationType;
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
 * <p>SPU 短视频绑定规则委托内容域 {@link MaterialRelationDomain}; 读取时关联表与素材表在内存组装</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class MaterialRelationFacadeImpl implements MaterialRelationFacade {

    private final MaterialRelationDomain materialRelationDomain;
    private final MaterialRelationRepository materialRelationRepository;
    private final MaterialRepository materialRepository;

    @Override
    public void syncSpuVideos(MaterialSpuVideoSyncRpcReq req) {
        materialRelationDomain.syncSpuVideos(req.getAccountId(), req.getSpuId(), req.getMaterialIds());
    }

    @Override
    public List<MaterialVideoVO> listSpuVideos(MaterialSpuVideoRpcQuery query) {
        List<MaterialRelationDTO> relations = materialRelationRepository
                .listByBiz(MaterialRelationType.SPU_SHORT_VIDEO, query.getSpuId());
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
                .listByBizIds(MaterialRelationType.SPU_SHORT_VIDEO, query.getSpuIdList()).stream()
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
