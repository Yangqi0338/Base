package com.newzkl.platform.base.biz.order.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.order.model.vo.OrderExt;
import com.newzkl.platform.base.biz.order.model.vo.OrderSpuInfo;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.IEnumCommaListTypeHandler;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.base.common.ddd.model.vo.ShipVO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.OldColumnName;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 交易单数据对象
 *
 * <p>一次支付行为的顶层单据, 下挂 spu_order / sku_order 两级明细</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "key", type = IndexTypeEnum.UNIQUE, fields = {"orderNo", "delFlag"})
})
public class OrderDO extends BaseDO {

    /**
     * 交易单号
     */
    private String orderNo;

    /**
     * 订单类型
     */
    private OrderEnum.OrderType orderType;

    /**
     * 外部订单号
     */
    private String outOrderNo;

    /**
     * 外部平台来源
     * @ext 三方单来源, 非外部单为 null
     */
    private ThirdPartyOrderEnum.PlatformTypeEnum platformType;

    /**
     * 渠道商ID
     */
    @Index
    private Long channelId;

    /**
     * 视频营销来源ID
     */
    @Index
    private Long videoId;

    /**
     * 供应商ID
     */
    private Long supplierId;

    /**
     * spuId
     * @ext String 冗余, 为多 spu 下单兼容 (当前仅单 spu)
     */
    private String spuId;

    /**
     * 收货信息
     */
    @JsonSerializable
    private ShipVO shipVO;

    /**
     * 订单备注
     */
    private String remark;
    
    /**
     * 货款金额
     */
    private Money supplierAmount;
    /**
     * 选品金额
     */
    private Money goodsAmount;
    /**
     * 铺货金额
     */
    private Money storeAmount;
    /**
     * 服务费: 渠道商应付
     */
    private Money serviceAmount;
    /**
     * 选品运费
     */
    private Money freightAmount;
    /**
     * 优惠金额
     */
    private Money discountAmount;
    /**
     * 渠道商支付金额 = goodsAmount + serviceAmount
     */
    private Money channelPayAmount;
    /**
     * 订单金额(会员显示) = storeAmount + freightAmount - discountAmount
     */
    private Money totalAmount;
    /**
     * 会员支付金额
     */
    @OldColumnName("memberAmount")
    private Money payAmount;

    /**
     * 订单状态
     */
    @Index
    private OrderEnum.State orderState;

    /**
     * C端支付状态
     */
    private CommonEnum.YesOrNo memberPayState;

    /**
     * 渠道商支付状态
     */
    private CommonEnum.YesOrNo channelPayState;

    /**
     * 支付时间
     */
    @Index
    private LocalDateTime payTime;

    /**
     * 支付方式
     */
    private PaymentEnum.PayType payType;

    /**
     * 订单状态流转日志
     * @ext 逗号分隔, 元素 name/code 双兼容解析
     */
    @TableField(typeHandler = IEnumCommaListTypeHandler.class)
    private List<OrderEnum.State> orderStateLog;

    /**
     * 门店ID
     */
    @Index
    private Long storeId;

    /**
     * C端会员ID
     */
    @Index
    private Long memberId;

    /**
     * 关闭时间
     */
    private LocalDateTime closeTime;

    /**
     * 发货完成时间
     *
     * <p>主单全部发完转待收货时回填, 免去回查状态记录</p>
     */
    private LocalDateTime deliveredTime;

    /**
     * 确认收货时间
     *
     * <p>主单转已收货时回填, 免去回查状态记录</p>
     */
    private LocalDateTime receiveTime;

    /**
     * 是否有售后
     */
    private CommonEnum.YesOrNo refund;

    /**
     * 会员删除标记
     * @ext YES 显示(未删除), NO 会员已删除; 仅隐藏会员端查询, 后台/渠道商/供应商仍可见
     */
    @ColumnDefault("1")
    private CommonEnum.YesOrNo showDelFlag;

    /**
     * 订单拓展信息
     */
    @JsonSerializable
    private OrderExt orderExt;

    /**
     * SPU快照信息
     */
    @JsonSerializable
    @TableField
    private List<OrderSpuInfo> spuInfoList;

    /**
     * 门店SKU ID集合(逗号分隔)
     */
    private String storeSkuId;

    /**
     * 门店SPU ID集合(逗号分隔)
     */
    private String storeSpuId;

    /**
     * CCI 分销活动ID
     * @ext 普通单为 null
     */
    @Index
    private Long activityId;

    /**
     * CCI 分销活动编号
     * @ext 追溯冗余
     */
    private String activityNo;

    /**
     * CCI 支付个数
     * @ext 组合支付时回填, 默认 0
     */
    @ColumnDefault("0")
    private Money cciPayAmount;

    /**
     * 余额支付金额
     * @ext 组合支付时回填, 默认 0
     */
    @ColumnDefault("0")
    private Money balancePayAmount;

    /**
     * 分佣余额总额
     * @ext 分佣发放后回填, 默认 0
     */
    @ColumnDefault("0")
    private Money commissionBalanceTotal;

    /**
     * 分佣 CCI 总个数
     * @ext 分佣发放后回填, 默认 0
     */
    @ColumnDefault("0")
    private Money commissionCciTotal;

    /**
     * CCI 分销活动结算节点
     * @ext 下单时自活动快照落库, 分佣在订单到达该节点时触发; 普通单为 null
     */
    private CciActivityEnum.SettleNode settleNode;

    /**
     * CCI 分销活动售后限制项集合
     * @ext 下单时自活动快照落库, 逗号分隔存储 (元素 name/code 双兼容解析); 取消/售后拦截按此判断, 普通单为 null
     */
    @TableField(typeHandler = IEnumCommaListTypeHandler.class)
    private List<CciActivityEnum.RefundFlag> refundLimitList;
}
