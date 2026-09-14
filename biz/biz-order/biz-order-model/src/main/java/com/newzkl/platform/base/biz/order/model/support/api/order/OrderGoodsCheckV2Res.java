package com.newzkl.platform.base.biz.order.model.support.api.order;

import com.newzkl.platform.base.biz.order.model.pallet.FreightCalcCommand;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.StoreGoodsDetailRpcVO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 订单商品交易res
 * @author sijiwang
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderGoodsCheckV2Res implements Serializable {

    /** 商品信息 */
    private List<StoreGoodsDetailRpcVO> goodsInfo;

    /** 商品运费（兼容性保留，不再填充） */
    private Map<Long, Money> goodsFreight;

    /**
     * 本地商品
     */
    private List<OrderSkuVO> localGoods;

    /**
     * 外部商品
     */
    private List<OrderSkuVO> outGoods;

    /**
     * 运费计算命令列表（供 order 模块使用）
     */
    private List<FreightCalcCommand> freightCommands;
}