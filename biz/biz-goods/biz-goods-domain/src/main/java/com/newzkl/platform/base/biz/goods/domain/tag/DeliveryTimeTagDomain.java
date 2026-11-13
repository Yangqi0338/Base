package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 商品发货时效标签派生
 */
@Service
@RequiredArgsConstructor
public class DeliveryTimeTagDomain {
    private final SpuRepository spuRepository;

    /**
     * 批量派生发货时效标签
     *
     * @param spuIds 平台商品主键
     * @return 发货时效标签，未配置发货时效的商品不返回
     */
    public List<SpuTagDTO> derive(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return List.of();
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(spuIds);
        return spuRepository.listSelect(query).stream()
                .filter(spu -> spu.getDeliverTimeType() != null)
                .map(this::toTag)
                .toList();
    }

    private SpuTagDTO toTag(SpuDTO spu) {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setSpuId(spu.getId());
        tag.setTagCode(SpuTagDefinition.DELIVERY_TIME);
        tag.setDeliveryDays(deliveryDays(spu.getDeliverTimeType(), spu.getMaxDeliverDay()));
        return tag;
    }

    private static Integer deliveryDays(SpuEnum.DeliverTimeType type, Integer maxDays) {
        return switch (type) {
            case DAY_LESS_1 -> 1;
            case DAY_LESS_2 -> 2;
            case DAY_LESS_3 -> 3;
            case DAY_LESS_7 -> 7;
            case DAY_MORE_7 -> maxDays != null && maxDays > 7 ? maxDays : null;
        };
    }
}
