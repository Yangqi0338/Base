package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 套餐购买次数统计查询
 *
 * @author KC
 */
@Data
public class PackagePurchaseCountRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 购买账号ID
     */
    private Long accountId;

    /**
     * 购买人身份
     */
    private AccountEnum.Identity identity;

    /**
     * 套餐ID集合
     */
    private List<Long> packageIds;
}
