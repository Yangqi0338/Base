package com.newzkl.platform.base.biz.finance.model.purse.req;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 三方账户分页查询
 *
 * @author kc
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AccountTripartitePurseQuery extends BizPageQuery {

    /**
     * 身份类型（对应 account_tripartite_purse.account_type）
     */
    private PurseEnum.TripartitePurchasePlatform accountType;

    /**
     * 记录类型（对应 account_tripartite_purse.data_type）
     */
    private PurseEnum.TripartitePurseDataType dataType;

    /**
     * 银行卡号（对应 account_tripartite_purse.bank_no）
     */
    private String bankNo;
}