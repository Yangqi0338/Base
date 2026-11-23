package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.util.List;

/**
 * 套餐购买记录出站端口
 *
 * <p>套餐可售展示读取当前账号已购次数, 经财务域只读契约获取</p>
 *
 * @author KC
 */
public interface PackagePurchaseRecordApi {

    /**
     * 统计账号在指定套餐集合下的已购次数
     *
     * @param accountId  购买账号ID
     * @param identity   购买人身份
     * @param packageIds 套餐ID集合
     * @return 已购次数
     */
    long countPurchased(Long accountId, AccountEnum.Identity identity, List<Long> packageIds);
}
