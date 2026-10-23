package com.newzkl.platform.base.biz.goods.domain.service.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.repository.ThirdPartyGoodsRepository;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.facade.model.thirdparty.ThirdPartyGoodsRecordDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 第三方商品同步领域服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThirdPartyGoodsDomainImpl implements ThirdPartyGoodsDomain {

    private final ThirdPartyGoodsRepository goodsRepository;

    private final SpuRepository spuRepository;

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
    public Long syncSpuOutState(String outSpuId, Integer outState) {
        Long spuId = spuRepository.spuId(SpuEnum.ChannelType.OUT, outSpuId);
        if (spuId == null) {
            log.warn("三方商品状态同步查无 SPU outSpuId={} outState={}", outSpuId, outState);
            return null;
        }
        SpuDTO spuUpdate = new SpuDTO();
        spuUpdate.setId(spuId);
        spuUpdate.setState(SpuEnum.State.PLATFORM_DOWN);
        spuUpdate.setOutState(outState);
        spuRepository.spuUpdate(spuUpdate);
        log.info("三方商品状态同步回写 spuId={} outSpuId={} state=PLATFORM_DOWN outState={}", spuId, outSpuId, outState);
        return spuId;
    }
}
