package com.newzkl.platform.base.biz.goods.application.goods.service.goods.impl;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * 商品详情应用服务读链路测试
 *
 * <p>用户裁决 (94): 供应商名称改为 {@code spu.expand.accountName} 快照, 详情不再跨域实时查询;
 * 销量查询统一用 {@code sellNum}, 出参由 {@link SpuVO#getSellNum()} 充血为
 * 真实销量 + 虚拟销量 ({@code expand.virtualSaleNum})。纯 JUnit 5 + Mockito, 不启动 Spring。</p>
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

    @InjectMocks
    private GoodsQueryServiceImpl goodsQueryService;

    /**
     * 详情: 出参 sellNum 由 SpuVO 充血 = 真实销量 + 虚拟销量
     */
    @Test
    @DisplayName("详情: sellNum 出参 = sellNum + virtualSaleNum")
    void spuVO_shouldDecorateSellNum() {
        SpuVO spuVO = new SpuVO();
        spuVO.setId(SPU_ID);
        spuVO.setAccountId(ACCOUNT_ID);
        spuVO.setSellNum(7);
        spuVO.getExpand().setVirtualSaleNum(5);
        stubDetail(spuVO);

        SpuVO result = goodsQueryService.spuVO(SPU_ID, false);

        // 字段存真实 7, getter 出参 7+5=12; 服务层不再写 saleNum
        assertEquals(12, result.getSellNum());
    }

    /**
     * 详情: 真实销量未回填时出参保持 null (不虚构 0)
     */
    @Test
    @DisplayName("详情: 未回填销量时 sellNum 为 null")
    void spuVO_shouldKeepSellNumNullWhenAbsent() {
        SpuVO spuVO = new SpuVO();
        spuVO.setId(SPU_ID);
        stubDetail(spuVO);

        SpuVO result = goodsQueryService.spuVO(SPU_ID, false);

        assertNull(result.getSellNum());
    }

    /**
     * 详情: 供应商名称直接取 expand 快照, 不再跨域查询
     */
    @Test
    @DisplayName("详情: accountName 取 expand 快照")
    void spuVO_shouldReadAccountNameFromSnapshot() {
        SpuVO spuVO = new SpuVO();
        spuVO.setId(SPU_ID);
        spuVO.setAccountId(ACCOUNT_ID);
        spuVO.getExpand().setAccountName("杭州某某供应商");
        stubDetail(spuVO);

        SpuVO result = goodsQueryService.spuVO(SPU_ID, false);

        assertEquals("杭州某某供应商", result.getExpand().getAccountName());
    }

    /**
     * 详情: 快照缺失时保持 null, 不报错
     */
    @Test
    @DisplayName("详情: accountName 快照缺失保持 null")
    void spuVO_withoutSnapshotShouldKeepNull() {
        SpuVO spuVO = new SpuVO();
        spuVO.setId(SPU_ID);
        spuVO.setAccountId(ACCOUNT_ID);
        stubDetail(spuVO);

        SpuVO result = goodsQueryService.spuVO(SPU_ID, false);

        assertNull(result.getExpand().getAccountName());
    }

    /**
     * 桩: SPU 主体 + 空 SKU/属性/视频
     *
     * @param spuVO 详情主体
     */
    private void stubDetail(SpuVO spuVO) {
        when(spuDomain.voByQuery(any())).thenReturn(spuVO);
        when(spuDomain.skuVOList(any(SkuQuery.class))).thenReturn(List.of());
        when(spuDomain.querySpuAttributeList(any(SpuAttributeQuery.class))).thenReturn(List.<SpuAttributeVO>of());
        when(spuDomain.videoList(anyLong())).thenReturn(List.of());
    }
}
