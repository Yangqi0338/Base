package com.newzkl.platform.base.biz.goods.domain.service.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.repository.ThirdPartyGoodsRepository;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.facade.model.thirdparty.ThirdPartyGoodsRecordDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 第三方商品同步领域服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThirdPartyGoodsDomainImpl implements ThirdPartyGoodsDomain {

    private final ThirdPartyGoodsRepository goodsRepository;

    private final SpuRepository spuRepository;

    private final DistributionApi distributionApi;

    @Override
    @Transactional
    public void recordAction(ThirdPartyOrderEnum.PlatformTypeEnum platformType, String outSpuId, String interfaceName,
                             String requestJson, String responseJson, CommonEnum.RequestStatusEnum requestStatus, String errorMessage) {
        ThirdPartyGoodsRecordDTO record = ThirdPartyGoodsRecordDTO
                .init(platformType, outSpuId, interfaceName, requestJson, responseJson, requestStatus, errorMessage);
        goodsRepository.saveRecord(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long syncSpuOutState(String outSpuId, PalletGoodsEnum.OutState outState, ThirdPartyOrderEnum.PlatformTypeEnum platformType) {
        Long spuId = spuRepository.spuId(SpuEnum.ChannelType.OUT, outSpuId, platformType);
        if (spuId == null) {
            log.warn("三方商品状态同步查无 SPU outSpuId={} outState={}", outSpuId, outState);
            return null;
        }
        SpuDTO spuUpdate = new SpuDTO();
        spuUpdate.setId(spuId);
        spuUpdate.setState(SpuEnum.State.PLATFORM_DOWN);
        spuUpdate.setOutState(outState);
        spuRepository.spuUpdate(spuUpdate);
        // 平台下架后联动该 SPU 全部渠道商铺货行, 避免渠道商继续售卖状态已变化的商品
        distributionApi.down(List.of(spuId));
        log.info("三方商品状态同步回写 spuId={} outSpuId={} state=PLATFORM_DOWN outState={} 渠道铺货已联动下架",
                spuId, outSpuId, outState);
        return spuId;
    }
}
