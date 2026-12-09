package com.newzkl.platform.base.biz.supplier.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;

import java.util.List;

/**
 * 供应商账号出站端口
 *
 * <p>供应商域只通过本端口访问 account，infrastructure 层再委托 AccountFacade。</p>
 *
 * @author KC
 */
public interface AccountApi {

    /**
     * 修改账号基础信息
     *
     * @param account 账号信息
     * @return 是否成功
     */
    boolean editAccount(AccountRpcVO account);

    /**
     * 按账号 ID 批量查询账号信息
     *
     * @param accountIds 账号 ID 列表
     * @return 账号信息列表
     */
    List<AccountRpcVO> accountInfoByIds(List<Long> accountIds);
}
