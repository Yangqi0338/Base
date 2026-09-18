package com.newzkl.platform.base.common.ddd.facade;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 钱包查询入参
 *
 * <p>迁移: 跨域 finance 结构 {@code com.zkl.scm.finance.rpc.model.purse.req.AccountPurseReq}
 * 降级为 account 本地端口 DTO。</p>
 *
 * @author KC
 */
@Data
public class AccountPurseRpcQuery implements Serializable {

    public void setAccountId(Long accountId) {
        this.accountIdList = QuerySupport.doWrapperList(accountIdList, accountId);
    }

    /**
     * 账户ID集合
     */
    private List<Long> accountIdList;

    /**
     * 账户类型
     */
    private AccountEnum.Identity identity;

    /**
     * 钱包类型
     */
    private List<PurseEnum.Type> purseTypeList;

    public void setPurseType(PurseEnum.Type purseType) {
        this.purseTypeList = QuerySupport.doWrapperList(purseTypeList, purseType);
    }
}
