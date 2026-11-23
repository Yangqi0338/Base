package com.newzkl.platform.base.biz.finance.facade;

import com.newzkl.platform.base.biz.finance.facade.model.PackagePurchaseCountRpcQuery;

/**
 * 套餐购买记录只读契约
 *
 * <p>供套餐可售展示读取当前账号已购次数, 不暴露购买记录内部模型</p>
 *
 * @author KC
 */
public interface PackagePurchaseRecordFacade {

    /**
     * 统计账号在指定套餐集合下的已购次数
     *
     * <p>包含待支付与购买成功记录, 已关闭不计入</p>
     *
     * @param query 账号、身份与套餐ID集合
     * @return 已购次数
     */
    long countPurchased(PackagePurchaseCountRpcQuery query);
}
