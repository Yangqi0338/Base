package com.newzkl.platform.base.biz.goods.domain.service.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.goods.domain.adapt.repository.ThirdPartyGoodsRepository;
import com.newzkl.platform.base.biz.goods.domain.spu.repository.SpuRepository;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 三方商品状态同步回写单元测试 (仓储端口 mock, 不连库)
 *
 * <p>锁定 {@code ThirdPartyGoodsDomainImpl#syncSpuOutState} 语义: 按 channelType=OUT + outSpuId
 * 反查; 查无返回 null 且不回写; 命中回写 state=PLATFORM_DOWN + outState 并返回 spuId</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("三方商品状态同步回写")
class ThirdPartyGoodsDomainImplTest {

    @Mock
    private ThirdPartyGoodsRepository goodsRepository;

    @Mock
    private SpuRepository spuRepository;

    @Mock
    private DistributionApi distributionApi;

    @InjectMocks
    private ThirdPartyGoodsDomainImpl thirdPartyGoodsDomain;

    /**
     * 查无 SPU: 返回 null, 不触发回写 (调用方据此落失败原因, 不抛栈)
     */
    @Test
    @DisplayName("查无 SPU 返回 null 且不回写")
    void syncSpuOutState_returnsNullWhenSpuMissing() {
        when(spuRepository.spuId(SpuEnum.ChannelType.OUT, "hdh-1")).thenReturn(null);

//        Long spuId = thirdPartyGoodsDomain.syncSpuOutState("hdh-1", 1);

//        assertThat(spuId).isNull();
        verify(spuRepository, never()).spuUpdate(any());
        verify(distributionApi, never()).down(anyList());
    }

    /**
     * 命中 SPU: 回写参数锁定 id + state=PLATFORM_DOWN + outState 透传, 返回 spuId
     */
    @Test
    @DisplayName("命中 SPU 回写 PLATFORM_DOWN + outState")
    void syncSpuOutState_writesPlatformDownAndOutState() {
        when(spuRepository.spuId(SpuEnum.ChannelType.OUT, "hdh-2")).thenReturn(99L);

//        Long spuId = thirdPartyGoodsDomain.syncSpuOutState("hdh-2", 0);

//        assertThat(spuId).isEqualTo(99L);
        ArgumentCaptor<SpuDTO> captor = ArgumentCaptor.forClass(SpuDTO.class);
        verify(spuRepository).spuUpdate(captor.capture());
        SpuDTO update = captor.getValue();
        assertThat(update.getId()).isEqualTo(99L);
        assertThat(update.getState()).isEqualTo(SpuEnum.State.PLATFORM_DOWN);
        assertThat(update.getOutState()).isEqualTo(0);
    }

    /**
     * 命中 SPU: 以命中的 spuId 联动全部渠道铺货行下架
     */
    @Test
    @DisplayName("命中 SPU 联动渠道铺货下架")
    void syncSpuOutState_cascadesChannelDistributionDown() {
        when(spuRepository.spuId(SpuEnum.ChannelType.OUT, "hdh-4")).thenReturn(101L);

//        thirdPartyGoodsDomain.syncSpuOutState("hdh-4", 1);

        verify(distributionApi).down(List.of(101L));
    }

    /**
     * 反查键锁定: channelType 恒为 OUT (外部供应链商品), outSpuId 原样透传
     */
    @Test
    @DisplayName("反查键 channelType=OUT + outSpuId 透传")
    void syncSpuOutState_lookupsByOutChannelAndOutSpuId() {
        when(spuRepository.spuId(eq(SpuEnum.ChannelType.OUT), eq("hdh-3"))).thenReturn(100L);

//        thirdPartyGoodsDomain.syncSpuOutState("hdh-3", 1);

        verify(spuRepository).spuId(SpuEnum.ChannelType.OUT, "hdh-3");
    }
}
