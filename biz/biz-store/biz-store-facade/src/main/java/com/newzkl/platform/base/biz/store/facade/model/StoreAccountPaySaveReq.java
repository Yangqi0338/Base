package com.newzkl.platform.base.biz.store.facade.model;

import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.io.Serializable;

/**
 * 门店客户支付事件入参
 *
 * <p>订单支付成功后由订单域发起: 首次支付建立门店与会员的绑定关系, 已有绑定不重复新增</p>
 *
 * @author KC
 */
@Data
public class StoreAccountPaySaveReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 门店id
     */
    private Long storeId;

    /**
     * 会员账号id
     */
    private Long accountId;

    /**
     * 支付金额
     */
    private Money payAmount;
}
