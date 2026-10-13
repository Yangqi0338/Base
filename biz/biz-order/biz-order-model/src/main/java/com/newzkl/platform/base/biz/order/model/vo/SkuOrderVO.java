package com.newzkl.platform.base.biz.order.model.vo;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SKU订单
 * @author fang
 */
@Data
public class SkuOrderVO extends BaseRes {
     /**
      * 订单ID
      */
     private Long orderId;
     /**
      * 交易单号
      */
     private String orderNo;
     /**
      * SKU订单号
      */
     private String skuOrderNo;
     /**
     * 金额
     */
     @JsonUnwrapped
     private OrderAmountVO amount;
     /**
     * 订单状态
     */
     private OrderEnum.State orderState;
     /**
      * spuId
      */
     private Long spuId;
     /**
      * 供应商ID
      */
     private Long supplierId;
     /**
      * 订单来源平台(null=内部单, 三方单必有值)
      */
     private ThirdPartyOrderEnum.PlatformTypeEnum platformType;
     /**
      * 结算配置
      */
     private SettlementConfigVO settlementConfigVO;
     /**
      * skuID
      */
     private Long skuId;
     /**
      * 购买数量
      */
     private Integer count;
     /**
      * spu信息
      */
     @JsonUnwrapped(prefix = "spu")
     private OrderSpuInfo spuInfo;
     /**
      * sku信息
      */
     @JsonUnwrapped(prefix = "sku")
     private OrderSkuInfo skuInfo;
     /**
      * 发货数量
      */
     private Integer deliverCount;
     /**
      * 售后中数量
      */
     private Integer refundingCount;
     /**
      * 已售后数量
      */
     private Integer refundedCount;
     /**
      * 订单状态流转日志,逗号隔开
      */
     private List<OrderEnum.State> orderStateLog;
     /**
      * 发货完成时间
      */
     private LocalDateTime deliveredTime;
     /**
      * 确认收货时间
      */
     private LocalDateTime receiveTime;
     /**
      * 结算节点
      */
     private EarningsEnum.SettleType settleOrderType;
     /**
      * 结算发送状态
      */
     private CommonEnum.YesOrNo settleSendState;
    /**
     * 物流信息
     */
     private List<DeliverVO> deliverVOList;

    /**
     * 门店SKU ID(store_goods 表, dataType=1)
     */
    private Long storeSkuId;
    /**
     * 门店SPU ID(store_goods 表, dataType=0)
     */
    private Long storeSpuId;

    /**
     * 门店id 传参用
     */
    private Long storeId;

    /**
     * 根据服务费配置构建订单服务费(落 amount.serviceAmount)
     */
    public void buildServiceChange(ChannelNowServiceFeeRes channelNowServiceFee) {
        if (this.amount == null) {
            this.amount = OrderAmountVO.init();
        }
        this.amount.setServiceAmount(BizUtil.percent(this.amount.getGoodsAmount(), channelNowServiceFee.getPlatformNowValue(), 2));
    }
}