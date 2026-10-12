package com.newzkl.platform.base.biz.order.model.dto;

import cn.hutool.core.util.NumberUtil;

import com.newzkl.platform.base.biz.order.model.vo.OrderAmountVO;
import com.newzkl.platform.base.biz.order.model.vo.OrderSkuInfo;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author muc_fang
 * @Description: sku订单
 * @date 2023/11/289:38
 */
@Data
public class SkuOrderDTO extends BaseDTO {
    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * SKU订单号
     */
    private String skuOrderNo;

    /**
     * 门店id 传参用
     */
    private Long storeId;
    /**
     * 订单状态
     */
    private OrderEnum.State orderState;
    /**
     * 发货时间
     */
    private LocalDateTime deliverTime;
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 结算配置
     */
    private SettlementConfigVO settlementConfigVO;
    /**
     * 订单来源平台(null=内部单, 三方单必有值)
     */
    private ThirdPartyOrderEnum.PlatformTypeEnum platformType;
    /**
     * SPU_ID
     */
    private Long spuId;
    /**
     * skuID
     */
    private Long skuId;
    /**
     * 门店SKU ID(store_goods 表, dataType=1)
     */
    private Long storeSkuId;
    /**
     * 门店SPU ID(store_goods 表, dataType=0)
     */
    private Long storeSpuId;
    /**
     * 购买数量
     */
    private Integer count;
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
     * sku信息
     */
    private OrderSkuInfo skuInfo;
    /**
     * spu信息
     */
    private OrderSpuInfo spuInfo;
    /**
     * 金额
     */
    private OrderAmountVO amount;

    private static final BigDecimal BIG_100 = new BigDecimal(100);

    /**
     * 按比例(百分数)计算金额, ratio 为百分数 (如 5 表示 5%)
     * @ext ratio 为百分数(如 5 表示 5%), 返回计算后的金额
     */
    public static Money percent(Money value, Double ratio){
        if (value == null || value.isNull() || ratio == null) {
            return Money.ZERO;
        }
        return Money.of(NumberUtil.div(NumberUtil.mul(BigDecimal.valueOf(ratio), BigDecimal.valueOf(value.getCent())), BIG_100).longValue());
    }

    /**
     * 根据服务费配置构建订单服务费(落 amount.serviceAmount)
     */
    public void buildServiceChange(ChannelNowServiceFeeRes channelNowServiceFee) {
        if (this.amount == null) {
            this.amount = OrderAmountVO.init();
        }
        this.amount.setServiceAmount(percent(this.amount.getGoodsAmount(), channelNowServiceFee.getPlatformNowValue()));
    }
}
