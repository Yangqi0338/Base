package com.newzkl.platform.base.biz.order.domain.adapt.api;



import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;

import java.util.List;

/**
 * 账户出站端口
 *
 * @author KC
 */
public interface AccountApi {

    /**
     * 按账户ID批量查询账户信息
     *
     * @param accountIdList 账户ID列表
     * @return 账户信息列表, 恒非 null
     */
    List<AccountGroupVO> listAccountByIds(List<Long> accountIdList);

    /**
     * 按昵称查询会员账户ID
     *
     * @param nickname 会员昵称
     * @return 会员账户ID列表, 恒非 null
     */
    List<Long> queryMember(String nickname);

    /**
     * 获取账号信息
     *
     * @param id
     * @return
     */
    AccountGroupVO accountInfo(Long id);
    AccountGroupVO channelInfo(Long id);

    /**
     * 查询 C 端会员小程序 openId
     *
     * @param memberId 会员账号ID
     * @return openId, 未绑定返回 null
     */
    String queryWxOpenId(Long memberId);


}
