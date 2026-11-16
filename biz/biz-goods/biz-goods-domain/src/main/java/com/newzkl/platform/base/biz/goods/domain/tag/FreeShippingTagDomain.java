package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.FreightTemplateApi;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 商品包邮标签派生
 */
@Service
@RequiredArgsConstructor
public class FreeShippingTagDomain {
    private final SpuRepository spuRepository;
    private final FreightTemplateApi freightTemplateApi;

    /**
     * 批量派生包邮标签
     *
     * @param spuIds 平台商品主键
     * @return 包邮标签，未配置运费模板或模板非包邮的商品不返回
     */
    public List<SpuTagDTO> derive(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return List.of();
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(spuIds);
        List<SpuDTO> spus = spuRepository.listSelect(query).stream()
                .filter(spu -> spu.getFreightTemplateId() != null)
                .toList();
        if (spus.isEmpty()) {
            return List.of();
        }
        Set<Long> templateIds = spus.stream().map(SpuDTO::getFreightTemplateId).collect(Collectors.toSet());
        Map<Long, FreightTemplateInfo> templates = freightTemplateApi.mapByIds(templateIds);
        return spus.stream()
                .filter(spu -> isFreePost(templates.get(spu.getFreightTemplateId())))
                .map(this::toTag)
                .toList();
    }

    private static boolean isFreePost(FreightTemplateInfo template) {
        return template != null && template.getFreePost() == CommonEnum.YesOrNo.YES;
    }

    private SpuTagDTO toTag(SpuDTO spu) {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setSpuId(spu.getId());
        tag.setTagCode(SpuTagDefinition.FREE_SHIPPING);
        return tag;
    }
}
