package com.newzkl.platform.base.biz.order.model.vo;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.DesensitizedUtil;

import com.newzkl.platform.base.biz.order.model.enums.OrderTypeEnum;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.PatternUtil;
import com.newzkl.platform.base.common.ddd.model.annotation.ChainBizNoField;
import com.newzkl.platform.base.common.ddd.model.enums.blockchain.BlockchainEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.Data;

import java.util.List;

/**
 * 交易单聚合
 * @author KC
 */
@Data
public class OrderRes extends OrderVO {

    /**
     * sku 订单
     */
    private List<SkuOrderVO> skuOrderList;

    /**
     * 扩展列1 订单类别 (泛化扩展列透传)
     * @ext 1=普通订单, 2=CCI活动订单 (字典权威 {@link OrderTypeEnum});
     *      由 ext_column2 (活动ID) 推导落库, 活动订单判定以此为准
     */
    private Integer extColumn1;

    /**
     * 扩展列2 活动ID (泛化扩展列透传)
     * @ext 普通单为 null; 订单表活动标记唯一真源, 取消/售后守卫与分佣读源按此判断,
     *      活动数据本体 (编号/快照/实扣) 见活动订单关联表
     */
    private Long extColumn2;

    /**
     * 订单业务区分类型
     * @ext 可空; 来源含义由消费方解释, 命名约定 域:场景
     */
    private String bizType;

    /**
     * 订单业务参数
     * @ext 可空; 约定 JSON 文本, 详情透出, 列表不返回
     */
    private String bizParam;

    /**
     * 余额支付金额
     * @ext 组合支付时回填, 默认 0 (支付口径数据, 留订单表)
     */
    private Money balancePayAmount;

    /**
     * CCI 支付金额
     * @ext 组合支付时回填, 默认 0 (CCI 实扣真源, 留订单表; 活动关联表另存追溯快照)
     */
    private Money cciPayAmount;

    /**
     * 交易单 id (存证业务编号, 订单支付成功存证以交易单主键取号)
     *
     * @return 主键
     */
    @Override
    @ChainBizNoField(bizType = BlockchainEnum.BizType.ORDER_PAY, accountType = PurseEnum.User.SUPPLIER)
    public Long getId() {
        return super.getId();
    }

    /**
     * 收货信息脱敏
     */
    public void doDesensitized() {
        String phone = DesensitizedUtil.mobilePhone(this.getShipPhone());
        this.setShipPhone(phone);
        this.setChannelName(PatternUtil.desensitized(this.getChannelName(), 3, 2));
    }

    public Integer getSkuCount(){
        if (CollUtil.isEmpty(skuOrderList)) return 0;
        return skuOrderList.stream().mapToInt(SkuOrderVO::getCount).sum();
    }

    /**
     * 是否可发起售后
     *
     * @return 订单状态非完成/关闭 且 售后中数量未覆盖全部 sku 时为 true
     */
    public CommonEnum.YesOrNo getHasRefund() {
        OrderEnum.State orderState = this.getOrderState();
        boolean isOrderStateForbid = (orderState == OrderEnum.State.SUCCESS || orderState == OrderEnum.State.CLOSE);
        boolean isSkuCountEqualRefunding = false;
        Integer skuCount = getSkuCount();
        Integer refundingCount = this.getRefundingCount();
        if (skuCount != null && refundingCount != null) {
            isSkuCountEqualRefunding = skuCount.equals(refundingCount);
        }
        return CommonEnum.YesOrNo.getByBool(!isOrderStateForbid && !isSkuCountEqualRefunding);
    }

}
