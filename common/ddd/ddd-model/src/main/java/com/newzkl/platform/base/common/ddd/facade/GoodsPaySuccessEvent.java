package com.newzkl.platform.base.common.ddd.facade;


import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author muc_fang
 * @Description:
 * @date 2023/12/1919:43
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class GoodsPaySuccessEvent implements Serializable {
    /**
     * 订单ID(主键)
     */
    private Long orderId;
    /**
     * 交易额
     * <p>由支付侧携带</p>
     */
    private Money amount;
    /**
     * 归属渠道商账号(该订单的渠道分销来源), 无渠道来源为 null
     * @ext 支付成功后由订单渠道来源携带
     */
    private Long channelId;
    /**
     * 订单归属门店ID(一单一店, 取订单主表 store_id)
     * @ext 铺货域消费时回填到商品行, 按门店累加销量
     */
    private Long storeId;
    /**
     * SKU订单分润信息
     */
    private List<SkuOrderMessageVO> skuOrderList;
    /**
     * 交易单支付成功信息
     */
    private List<OrderMessageVO> spuOrderList;
    /**
     * 业务真实发生时间(支付成功时刻; BI 宽表 eventTime 口径)
     */
    private LocalDateTime occurredAt;
}
