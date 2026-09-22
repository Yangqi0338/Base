package com.newzkl.platform.base.biz.order.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.common.core.model.money.Money;

import com.newzkl.platform.base.biz.order.model.vo.OrderSkuInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;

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
     * 总金额
     */
    private Money totalAmount;
    /**
     * 货款金额
     */
    private Money supplierAmount;
    /**
     * 订单状态
     */
    @Index
    private OrderEnum.State orderState;
    /**
     * 供应商ID
     */
    @Index
    private Long supplierId;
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
     * 外部SkuId
     */
    private String outSkuId;
    /**
     * 外部SpuId
     */
    private String outSpuId;
    /**
     * SPU渠道类型
     */
    @Index
    private SpuEnum.ChannelType spuChannelType;
    /**
     * spu名称(独立列, 与 orderSkuInfo JSON 内快照同源)
     */
    private String spuName;
    /**
     * 内嵌SPU/SKU信息(下沉自SpuOrder)
     *
     * @ext JSON 快照长度不定, 用 TEXT 避免 AutoTable 收窄 varchar(255) 时被已有数据撑爆
     */
    @JsonUnwrapped
    @JsonSerializable
    @ColumnType(value = MysqlTypeConstant.TEXT)
    private OrderSkuInfo orderSkuInfo;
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
     * @ext 逗号隔开
     */
    private String orderStateLog;
    /**
     * 结算节点
     */
    private EarningsEnum.SettleType settleOrderType;
    /**
     * 结算发送状态
     */
    private CommonEnum.YesOrNo settleSendState;
    /**
     * 总服务费
     */
    private Money totalServiceChange;
}
