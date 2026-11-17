package com.newzkl.platform.base.biz.goods.domain.tag;

import com.newzkl.platform.base.biz.goods.domain.config.GoodsTagProperties;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDTO;
import com.newzkl.platform.base.biz.goods.model.tag.SpuTagDefinition;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

/**
 * 商品新品标签派生
 */
@Service
@RequiredArgsConstructor
public class NewProductTagDomain {
    private final SpuRepository spuRepository;

    /**
     * 批量派生新品标签
     *
     * @param spuIds 平台商品主键
     * @return 新品标签，非在售或已超过新品周期的商品不返回
     */
    public List<SpuTagDTO> derive(List<Long> spuIds) {
        if (spuIds == null || spuIds.isEmpty()) {
            return List.of();
        }
        List<Long> ids = spuIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        SpuQuery query = new SpuQuery();
        query.setIdList(ids);
        LocalDate today = LocalDate.now();
        int periodDays = GoodsTagProperties.newProductDays;
        return spuRepository.listSelect(query).stream()
                .filter(spu -> isNew(spu, today, periodDays))
                .map(SpuDTO::getId)
                .map(NewProductTagDomain::toTag)
                .toList();
    }

    /**
     * 判断商品是否处于新品周期
     *
     * <p>首次上架当日计为第 1 个自然日, 第 31 个自然日自动取消;
     * 下架重上不重置, 非在售状态不输出</p>
     *
     * @param spu 商品事实
     * @param today 当前日期
     * @param periodDays 新品周期(自然日)
     * @return 是否命中新品
     */
    private static boolean isNew(SpuDTO spu, LocalDate today, int periodDays) {
        if (spu.getState() != SpuEnum.State.SALE || spu.getFirstListTime() == null) {
            return false;
        }
        long listedDays = ChronoUnit.DAYS.between(spu.getFirstListTime().toLocalDate(), today);
        return listedDays >= 0 && listedDays < periodDays;
    }

    private static SpuTagDTO toTag(Long spuId) {
        SpuTagDTO tag = new SpuTagDTO();
        tag.setSpuId(spuId);
        tag.setTagCode(SpuTagDefinition.NEW_PRODUCT);
        return tag;
    }
}
