package com.newzkl.platform.base.biz.content.domain.material;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.domain.adapt.repository.MaterialRelationRepository;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.biz.content.model.entity.MaterialRelationDTO;
import com.newzkl.platform.base.biz.content.model.entity.SpuSimpleDTO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 素材关联领域服务
 *
 * <p>商品短视频在素材上传时一次性建立与多个 SPU 的关联 (多对多); 本类只校验 SPU 存在且
 * 属于当前账号, 不再限制「一视频一 SPU」</p>
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class MaterialRelationDomain {

    private final MaterialRelationRepository relationRepository;
    private final SpuInfoApi spuInfoApi;

    /**
     * 为商品追加多个短视频关联
     *
     * @param accountId 当前账号 ID
     * @param spuId 商品 ID
     * @param materialIds 已校验的商品短视频 ID，按展示顺序
     */
    @Transactional(rollbackFor = Exception.class)
    public void appendSpuVideoRelations(Long accountId, Long spuId, List<Long> materialIds) {
        List<SpuSimpleDTO> spuList = spuInfoApi.listByIds(List.of(spuId));
        if (spuList.size() != 1 || !Objects.equals(accountId, spuList.get(0).getAccountId())) {
            throw new BusinessException(BaseErrorCode.PARAM, "商品不存在或不属于当前账号");
        }
        List<MaterialRelationDTO> existing = relationRepository.listByBiz(MaterialEnum.BizType.SPU_VIDEO, spuId);
        List<Long> existingIds = existing.stream().map(MaterialRelationDTO::getMaterialId).toList();
        int sort = existing.stream().map(MaterialRelationDTO::getSort).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(-1) + 1;
        List<MaterialRelationDTO> added = new ArrayList<>();
        for (Long materialId : materialIds.stream().distinct().toList()) {
            if (!existingIds.contains(materialId)) {
                added.add(MaterialRelationDTO.builder().materialId(materialId).bizId(spuId)
                        .type(MaterialEnum.BizType.SPU_VIDEO).sort(sort++).build());
            }
        }
        relationRepository.insertBatch(added);
    }

    /**
     * 为素材绑定多个 SPU
     *
     * <p>先清空该素材已有商品短视频关联, 再按入参顺序重建</p>
     *
     * @param accountId  账号 ID
     * @param materialId 素材主键
     * @param spuIdList  SPU 主键列表
     * @throws BusinessException SPU 不存在或不属于当前账号时抛出
     */
    @Transactional(rollbackFor = Exception.class)
    public void bindSpuVideos(Long accountId, Long materialId, List<Long> spuIdList) {
        if (materialId == null) {
            throw new BusinessException(BaseErrorCode.PARAM, "素材主键不能为空");
        }
        List<Long> idList = spuIdList == null ? List.of()
                : spuIdList.stream().filter(Objects::nonNull).distinct().toList();
        if (idList.isEmpty()) {
            throw new BusinessException(BaseErrorCode.PARAM, "关联商品不能为空");
        }
        List<SpuSimpleDTO> spuList = spuInfoApi.listByIds(idList);
        if (CollUtil.size(spuList) != idList.size()) {
            throw new BusinessException(BaseErrorCode.PARAM, "商品不存在");
        }
        Map<Long, SpuSimpleDTO> spuMap = spuList.stream()
                .collect(Collectors.toMap(SpuSimpleDTO::getId, Function.identity(), (left, right) -> left));
        List<MaterialRelationDTO> relations = new ArrayList<>(idList.size());
        for (int index = 0; index < idList.size(); index++) {
            Long spuId = idList.get(index);
            SpuSimpleDTO spu = spuMap.get(spuId);
            if (spu == null || !Objects.equals(accountId, spu.getAccountId())) {
                throw new BusinessException(BaseErrorCode.PARAM, "商品不存在或不属于当前账号");
            }
            relations.add(MaterialRelationDTO.builder()
                    .materialId(materialId)
                    .bizId(spuId)
                    .type(MaterialEnum.BizType.SPU_VIDEO)
                    .sort(index)
                    .build());
        }
        relationRepository.deleteByMaterialId(materialId);
        relationRepository.insertBatch(relations);
    }

    /**
     * 查素材关联的业务主键列表
     *
     * @param materialId 素材主键
     * @return 业务主键列表, 按关联顺序
     */
    public List<Long> businessKeysOfMaterial(Long materialId) {
        return relationRepository.listByMaterialId(materialId).stream()
                .map(MaterialRelationDTO::getBizId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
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
