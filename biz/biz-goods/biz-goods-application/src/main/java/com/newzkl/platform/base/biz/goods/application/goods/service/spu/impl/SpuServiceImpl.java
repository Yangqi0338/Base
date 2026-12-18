package com.newzkl.platform.base.biz.goods.application.goods.service.spu.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.biz.goods.domain.spi.ThirdPartyGoodsRecordProcessor;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.assembler.SpuAssembler;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.PalletSelectCommand;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 商品应用服务实现
 *
 * <p>职责为编排, 落库与状态流转委托 {@code SpuDomain}, 查询走 {@code SpuRepository} 端口</p>
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SpuServiceImpl implements SpuService {

    private final SpuDomain spuDomain;
    private final SpuRepository spuRepository;
    private final GoodsQueryService goodsQueryService;
    private final SpuAssembler spuAssembler;
    private final ThirdPartyGoodsRecordProcessor goodsProcessor;

    /**
     * 货盘选择商品
     *
     * <p>按直接来源和外部商品 ID 查重，先登记上游采购关系，再创建本地草稿。</p>
     *
     * @param command 货盘选品请求
     * @return 商品主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long palletSelectGoods(PalletSelectCommand command) {
        SpuVO spuVO = command.product();
        ThrowsException.isTrue(StrUtil.isBlank(spuVO.getOutSpuId()), SpuErrorCode.THIRD_PARTY_DATA_UNAVAILABLE);
        var strategy = goodsProcessor.requireStrategy(spuVO.getPlatformType());
        if (spuVO.getPlatformType() == null) {
            var supported = java.util.Arrays.stream(PlatformTypeEnum.values()).filter(strategy::supports).toList();
            ThrowsException.isTrue(supported.size() != 1, SpuErrorCode.THIRD_PARTY_REFRESH_UNAVAILABLE);
            spuVO.setPlatformType(supported.getFirst());
        }
        spuVO.setChannelType(SpuEnum.ChannelType.OUT);
        Long existsSpuId = spuRepository.spuId(SpuEnum.ChannelType.OUT, spuVO.getOutSpuId(), spuVO.getPlatformType());
        if (existsSpuId != null) {
            return existsSpuId;
        }
        strategy.selectProduct(spuVO.getOutSpuId());
        SpuDTO spuDTO = spuAssembler.vo2DTO(spuVO);
        spuDTO.setVideo(command.videos());
        strategy.bindLocalReferences(spuDTO);
        spuDTO.setIdentity(AccountEnum.Identity.PLATFORM);
        Long spuId = spuDomain.spuPreSave(spuDTO);
        log.info("[goods][spu] 货盘选品完成 spuId={} outSpuId={}", spuId, spuVO.getOutSpuId());
        return spuId;
    }

    @Override
    public SpuVO spuVO(Long spuId, boolean needExtraInfo) {
        return goodsQueryService.spuVO(spuId, needExtraInfo);
    }
}
