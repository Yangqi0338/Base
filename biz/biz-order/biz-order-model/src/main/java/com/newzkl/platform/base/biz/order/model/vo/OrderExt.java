package com.newzkl.platform.base.biz.order.model.vo;

import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.biz.order.model.support.api.order.OrderSkuVO;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 订单拓展信息(替 SpuOrderExt + OrderSnapVO, SpuOrder 层折叠后)
 * @author sijiwang
 */
@Data
public class OrderExt implements Serializable {

    private Long storeId;

    private String storeName;

    private String storeHead;

    private Long memberId;

    private String userName;

    private String nickName;

    private String memberHead;

    /**
     * 订单取消原因
     */
    private String cancelReason;

    /**
     * 订单关闭原因
     */
    private String closeReason;

    /**
     * 平台服务费
     */
    private Money platformServiceChange;

    /**
     * 运营商服务费
     */
    private Money operatorServiceChange;

    /**
     * 本地商品快照
     */
    private List<OrderSkuVO> localGoods;

    /**
     * 外部商品快照
     */
    private List<OrderSkuVO> outGoods;
}
