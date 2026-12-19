package com.newzkl.platform.base.biz.store.model.dto;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

/**
 * 门店银行账户信息
 */
@Data
public class StoreBankAccountDTO {

    /**
     * 银行卡号
     */
    private String bankNo;

    /**
     * 账户状态
     */
    private PurseEnum.TripartitePurchaseStatus userStatus;

    /**
     * 开户主体
     */
    private String accountName;

}
