package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.store.facade.StoreFacade;
import com.newzkl.platform.base.biz.store.facade.StoreGoodsFacade;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.ddd.facade.GoodsVO;
import com.newzkl.platform.base.common.ddd.facade.OrderGoodsCheckReq;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 下单铺货状态校验测试
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("下单铺货状态校验")
class GoodsApiImplOrderCheckStateTest {

    @Mock
    private ISpuFacade spuFacade;
    @Mock
    private StoreGoodsFacade storeGoodsFacade;
    @Mock
    private StoreFacade storeFacade;
    @InjectMocks
    private GoodsApiImpl goodsApi;

    @Test
    @DisplayName("平台下架铺货行拒绝下单")
    void rejectsPlatformUnlistedRow() {
        StoreGoodsDetailRpcVO row = new StoreGoodsDetailRpcVO();
        row.setId(100L);
        row.setSpuId(10L);
        row.setSkuId(11L);
        row.setDataType(1);
        row.setGoodsState(StoreGoodsEnum.State.PLATFORM_UNLISTED.getCode());
        row.setSpuState(SpuEnum.State.SALE);
        when(storeGoodsFacade.listByIdList(any())).thenReturn(List.of(row));

        OrderGoodsCheckReq req = new OrderGoodsCheckReq();
        req.setChannelId(20L).setStoreId(20L);
        GoodsVO goods = new GoodsVO();
        goods.setStoreGoodsId(100L);
        goods.setSkuId(11L);
        goods.setNum(1);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> goodsApi.orderCheck(req, List.of(goods)));
        org.junit.jupiter.api.Assertions.assertTrue(exception.getMessage().contains("商品未上架"));
    }
}
