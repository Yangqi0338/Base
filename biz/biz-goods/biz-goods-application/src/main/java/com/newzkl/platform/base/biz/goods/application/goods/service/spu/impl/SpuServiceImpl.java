package com.newzkl.platform.base.biz.goods.application.goods.service.spu.impl;

import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.biz.goods.application.goods.service.goods.GoodsQueryService;
import com.newzkl.platform.base.biz.goods.application.goods.service.spu.SpuService;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.assembler.SpuAssembler;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void outGoodsSync(SpuDTO spuDTO) {
        spuDomain.spuCreate(spuDTO);
    }
    /**
     * 货盘选择商品
     *
     * <p>按外部商品 ID 查重, 未重复则落为商品草稿 (归属平台)。</p>
     *
     * @param spuVO 商品视图对象
     * @return 商品主键
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long palletSelectGoods(SpuVO spuVO) {
        Long existsSpuId = spuRepository.spuId(
                spuVO.getChannelType(),
                spuVO.getOutSpuId());
        ThrowsException.isTrue(existsSpuId != null, SpuErrorCode.EXISTS);
        SpuDTO spuDTO = spuAssembler.vo2DTO(spuVO);
        spuDTO.setIdentity(AccountEnum.Identity.PLATFORM);
        return spuDomain.spuPreSave(spuDTO);
        log.info("[goods][spu] 货盘选品完成 spuId={} outSpuId={}", spuId, spuVO.getOutSpuId());
    }

    @Override
    public SpuVO spuVO(Long spuId, boolean needExtraInfo) {
        return goodsQueryService.spuVO(spuId, needExtraInfo);
    }
}
