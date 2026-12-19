package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.biz.store.model.dto.StoreBankAccountDTO;
import com.newzkl.platform.base.common.core.model.money.Money;

/**
 * 门店钱包域出站端口
 *
 * @author KC
 */
public interface PurseApi {

    /**
     * 查询渠道商采购金余额
     *
     * @param channelId 渠道商账号ID
     * @return 采购金余额，账号无关或钱包缺失返回零元
     */
    Money queryChannelPurchaseBalance(Long channelId);

    /**
     * 查询门店银行账户信息
     *
     * @param channelId 渠道商账号ID
     * @return 银行账户信息，账号为空或无汇付开户记录返回 null
     */
    StoreBankAccountDTO queryStoreBankAccount(Long channelId);
}
