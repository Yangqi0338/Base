package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.AccountPurseRpcQuery;

import java.util.List;

/**
 * 钱包域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface PurseApi {

    /**
     * 查询账户钱包额度
     *
     * @param req 钱包查询入参
     * @return 钱包额度列表, 无则空集合
     */
    List<PurseAmountRes> queryPurse(AccountPurseRpcQuery req);
}
