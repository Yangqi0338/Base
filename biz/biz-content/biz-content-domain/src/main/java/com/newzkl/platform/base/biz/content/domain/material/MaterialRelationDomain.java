package com.newzkl.platform.base.biz.content.domain.material;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRepository;
import com.newzkl.platform.base.biz.content.model.material.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.material.MaterialMediaType;
import com.newzkl.platform.base.biz.content.model.material.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.material.MaterialRelationType;
import com.newzkl.platform.base.biz.content.model.material.MaterialSource;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 素材关联领域服务
 *
 * <p>负责商品短视频绑定规则的唯一事实: 素材须存在、属于当前账号、来源为商品短视频、
 * 媒体类型为视频, 且一条素材最多绑定一个 SPU。项目视频等外置素材业务由各业务仓储直接写关联表</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class MaterialRelationDomain {

    private final MaterialRepository materialRepository;
    private final MaterialRelationRepository relationRepository;

    /**
     * 同步 SPU 的短视频绑定
     *
     * <p>{@code null} 表示不改动; 空列表表示清空; 其余按全量覆盖处理</p>
     *
     * @param accountId   账号 ID
     * @param spuId       SPU 主键
     * @param materialIds 短视频素材主键列表
     * @throws BusinessException 素材不存在、类型不符或已绑定其他 SPU 时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncSpuVideos(Long accountId, Long spuId, List<Long> materialIds) {
        if (materialIds == null || spuId == null) {
            return;
        }
        List<Long> idList = materialIds.stream().filter(Objects::nonNull).distinct().toList();
        if (idList.isEmpty()) {
            relationRepository.deleteByBiz(MaterialRelationType.SPU_SHORT_VIDEO, spuId);
            return;
        }
        if (accountId == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "账号信息缺失，无法绑定短视频");
        }
        List<MaterialDTO> materials = materialRepository.listByIds(accountId, idList);
        if (CollUtil.size(materials) != idList.size()) {
            throw new BusinessException(BaseErrorCode.PARAM, "短视频素材不存在或不属于当前账号");
        }
        Map<Long, MaterialDTO> materialMap = materials.stream()
                .collect(Collectors.toMap(MaterialDTO::getId, Function.identity(), (left, right) -> left));
        Set<Long> boundIds = relationRepository
                .listByMaterialIds(MaterialRelationType.SPU_SHORT_VIDEO, idList).stream()
                .filter(relation -> !spuId.equals(relation.getBizId()))
                .map(MaterialRelationDTO::getMaterialId)
                .collect(Collectors.toSet());
        List<MaterialRelationDTO> relations = new ArrayList<>(idList.size());
        for (int index = 0; index < idList.size(); index++) {
            Long materialId = idList.get(index);
            MaterialDTO material = materialMap.get(materialId);
            if (material == null) {
                throw new BusinessException(BaseErrorCode.PARAM, "短视频素材不存在或不属于当前账号");
            }
            if (material.getSource() != MaterialSource.SPU_VIDEO
                    || material.getMediaType() != MaterialMediaType.VIDEO) {
                throw new BusinessException(BaseErrorCode.PARAM, "仅支持商品短视频素材");
            }
            if (boundIds.contains(materialId)) {
                throw new BusinessException(BaseErrorCode.PARAM, "短视频已绑定其他商品，请先解除绑定");
            }
            relations.add(MaterialRelationDTO.builder()
                    .materialId(materialId)
                    .bizId(spuId)
                    .type(MaterialRelationType.SPU_SHORT_VIDEO)
                    .sort(index)
                    .build());
        }
        relationRepository.deleteByBiz(MaterialRelationType.SPU_SHORT_VIDEO, spuId);
        relationRepository.insertBatch(relations);
    }

    /**
     * 判断素材是否仍被任一业务对象引用
     *
     * @param materialId 素材主键
     * @return 被引用返回 true
     */
    public boolean bound(Long materialId) {
        return relationRepository.countByMaterialId(materialId) > 0;
    }
}
