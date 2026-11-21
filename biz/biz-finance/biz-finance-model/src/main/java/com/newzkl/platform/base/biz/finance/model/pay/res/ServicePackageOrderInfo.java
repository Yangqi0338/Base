package com.newzkl.platform.base.biz.finance.model.pay.res;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 服务套餐订单定位信息
 *
 * <p>支付单只存定位信息, 不保存套餐价格/有效期快照; 回调按当前套餐配置激活</p>
 *
 * @author KC
 */
@Data
public class ServicePackageOrderInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 套餐ID
     */
    private Long packageId;

    /**
     * 权益场景
     */
    private PrivilegeEnum.PlanType planType;

    /**
     * 端
     */
    private AccountEnum.Client client;

    /**
     * 购买单号
     * @ext 与支付单 orderNo 一致, 回调按此确认购买记录
     */
    private String purchaseNo;

    /**
     * 购买人昵称快照
     * @ext 下单时从登录上下文获取, 允许为空
     */
    private String buyerNickname;
}
