package com.newzkl.platform.base.biz.goods.application.goods.service.goods.impl;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.AccountBriefApi;
import com.newzkl.platform.base.biz.goods.domain.spu.service.SpuDomain;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuAttributeQuery;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 商品详情应用服务读链路测试
 *
 * <p>验证 {@code GET /goods/spu/spu} 与 {@code GET /audit/spu/detail} 的供应商名称回填:
 * 详情路径原先不经 {@code SpuDomainImpl#fillAccountName}, 出参 {@code expand.accountName} 恒空,
 * 前端审核详情「供应商」列与商品详情头部因此为空。</p>
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("商品详情读链路")
class GoodsQueryServiceImplTest {

    private static final Long SPU_ID = 3001L;
    private static final Long ACCOUNT_ID = 90001L;

    @Mock
    private SpuDomain spuDomain;
    @Mock
    private AccountBriefApi accountBriefApi;

    @InjectMocks
    private GoodsQueryServiceImpl goodsQueryService;

    @Test
    @DisplayName("详情: 按 accountId 回填 expand.accountName")
    void spuVO_shouldFillAccountName() {
        SpuVO spuVO = new SpuVO();
        spuVO.setId(SPU_ID);
        spuVO.setAccountId(ACCOUNT_ID);
        spuVO.setName("测试商品");
        when(spuDomain.voByQuery(any())).thenReturn(spuVO);
        when(spuDomain.skuVOList(any(SkuQuery.class))).thenReturn(List.of());
        when(spuDomain.querySpuAttributeList(any(SpuAttributeQuery.class))).thenReturn(List.<SpuAttributeVO>of());
        when(spuDomain.videoList(anyLong())).thenReturn(List.of());
        when(accountBriefApi.accountNameByIds(List.of(ACCOUNT_ID)))
                .thenReturn(Map.of(ACCOUNT_ID, "杭州某某供应商"));

        SpuVO result = goodsQueryService.spuVO(SPU_ID, false);

        assertEquals("杭州某某供应商", result.getExpand().getAccountName());
        verify(accountBriefApi).accountNameByIds(List.of(ACCOUNT_ID));
    }

    @Test
    @DisplayName("详情: 账号无命中时保持原值, 不抛异常")
    void spuVO_withoutAccountName_shouldKeepNull() {
        SpuVO spuVO = new SpuVO();
        spuVO.setId(SPU_ID);
        spuVO.setAccountId(ACCOUNT_ID);
        when(spuDomain.voByQuery(any())).thenReturn(spuVO);
        when(spuDomain.skuVOList(any(SkuQuery.class))).thenReturn(List.of());
        when(spuDomain.querySpuAttributeList(any(SpuAttributeQuery.class))).thenReturn(List.<SpuAttributeVO>of());
        when(spuDomain.videoList(anyLong())).thenReturn(List.of());
        when(accountBriefApi.accountNameByIds(List.of(ACCOUNT_ID))).thenReturn(Map.of());

        SpuVO result = goodsQueryService.spuVO(SPU_ID, false);

        assertNull(result.getExpand().getAccountName());
    }

    @Test
    @DisplayName("详情: accountId 为空时不查账号, 不报错")
    void spuVO_withoutAccountId_shouldSkipAccountQuery() {
        SpuVO spuVO = new SpuVO();
        spuVO.setId(SPU_ID);
        when(spuDomain.voByQuery(any())).thenReturn(spuVO);
        when(spuDomain.skuVOList(any(SkuQuery.class))).thenReturn(List.of());
        when(spuDomain.querySpuAttributeList(any(SpuAttributeQuery.class))).thenReturn(List.<SpuAttributeVO>of());
        when(spuDomain.videoList(anyLong())).thenReturn(List.of());

        SpuVO result = goodsQueryService.spuVO(SPU_ID, false);

        assertNull(result.getAccountId());
        assertNull(result.getExpand().getAccountName());
    }
}
