package com.newzkl.platform.base.biz.course.facade;

import com.newzkl.platform.base.biz.course.facade.model.CoursePurchaseRpcReq;

/**
 * 课程购买对外契约 (inbound provider)
 *
 * <p>消费方 = biz-finance 支付回调(支付成功回写订单状态 + 递增实际购买数), 由入口 starter 侧远程 consumer 接线。</p>
 *
 * <p>入参收敛为 facade 自带 model {@link CoursePurchaseRpcReq}。</p>
 *
 * @author KC
 */
public interface CoursePurchaseFacade {

    /**
     * 课程订单支付成功回调
     *
     * @param req 回调入参(课程ID + 账号ID + 课程编号)
     */
    void paySuccess(CoursePurchaseRpcReq req);
}
