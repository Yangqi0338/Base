package com.newzkl.platform.base.biz.content.domain.adapt.api;


import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;

import java.util.List;

/**
 * 账户出站端口
 */
public interface AccountApi {

    /**
     * 按账户ID批量查询账户信息
     *
     * @param accountIdList 账户ID列表
     * @return 账户信息列表, 恒非 null
     */
    List<AccountGroupVO> listAccountByIds(List<Long> accountIdList);
}
