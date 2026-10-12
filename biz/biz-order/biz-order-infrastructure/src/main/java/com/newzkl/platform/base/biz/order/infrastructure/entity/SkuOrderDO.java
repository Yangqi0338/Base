package com.newzkl.platform.base.biz.order.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.biz.order.model.vo.OrderSkuInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.IEnumCommaListTypeHandler;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author muc_fang
 * @Description: 订单
 * @date 2023/11/1014:50
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class SkuOrderDO extends BaseDO {

    /**
     * 交易单号
     */
    @Index
//    @OldColumnName("order_id")
    private String orderNo;
    /**
     * SKU订单号
     */
    @Index
    @BusinessCode(BusinessType.ORDER_SKU)
    private String skuOrderNo;
    /**
     * 选品金额
     */
    private Money goodsAmount;
    /**
     * 铺货金额
     */
    private Money storeAmount;
    /**
     * 运费金额
     */
    private Money freightAmount;
    /**
     * 货款金额
     */
    private Money supplierAmount;
    /**
     * 优惠金额
     */
    private Money discountAmount;
    /**
     * 服务费: 渠道商应付
     */
    private Money serviceAmount;
    /**
     * 渠道商支付金额 = goodsAmount + serviceAmount
     */
    private Money channelPayAmount;
    /**
     * 总金额
     */
    private Money totalAmount;
    /**
     * 会员支付金额
     */
    private Money payAmount;
    /**
     * 订单状态
     */
    @Index
    private OrderEnum.State orderState;
    /**
     * 供应商ID
     */
    @Index
    private Long accountId;
    /**
     * 订单来源平台(null=内部单, 三方单必有值)
     */
    private ThirdPartyOrderEnum.PlatformTypeEnum platformType;
    /**
     * spuID
     */
    @Index
    private Long spuId;
    /**
     * skuID
     */
    @Index
    private Long skuId;
    /**
     * SPU渠道类型
     */
    @Index
    private SpuEnum.ChannelType spuChannelType;
    /**
     * spu名称
     */
    private String spuName;
    /**
     * SKU信息
     */
    @JsonSerializable
    @TableField(value = "order_sku_info")
    private OrderSkuInfo skuInfo;
    /**
     * SPU信息
     */
    @JsonSerializable
    @TableField(value = "order_spu_info")
    private OrderSpuInfo spuInfo;
    /**
     * 购买数量
     */
    private Integer count;
    /**
     * 门店SPU ID(store_goods 表, dataType=0)
     */
    private Long storeSpuId;
    /**
     * 门店SKU ID(store_goods 表, dataType=1)
     */
    private Long storeSkuId;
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
     * 发货完成时间
     */
    private LocalDateTime deliveredTime;
    /**
     * 确认收货时间
     */
    private LocalDateTime receiveTime;
    /**
     * 订单状态流转日志
     * @ext 逗号隔开, 元素 name/code 双兼容解析
     */
    @TableField(typeHandler = IEnumCommaListTypeHandler.class)
    private List<OrderEnum.State> orderStateLog;
    /**
     * 结算节点
     */
    private EarningsEnum.SettleType settleOrderType;
    /**
     * 结算发送状态
     */
    private CommonEnum.YesOrNo settleSendState;
}
