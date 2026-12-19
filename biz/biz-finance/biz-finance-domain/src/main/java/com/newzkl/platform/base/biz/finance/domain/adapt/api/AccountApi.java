package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.ChannelRegisterReq;
import com.newzkl.platform.base.biz.finance.model.support.api.UpIdRes;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;

import java.util.List;

/**
 * 账户域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface AccountApi {

    /**
     * 查询账户基础信息 (仅头像 + 昵称)
     *
     * @param client    端类型
     * @param accountId 账户ID
     * @return 账户基础信息, 无则 null
     */
    AccountGroupVO account(AccountEnum.Client client, Long accountId);

    /**
     * 按账号ID批量查账户基础信息 (仅头像 + 昵称)
     *
     * @param client     端类型, 为空不限端
     * @param accountIds 账号ID列表
     * @return 账户基础信息列表, 恒非 null
     */
    List<AccountGroupVO> accounts(AccountEnum.Client client, List<Long> accountIds);

    /**
     * 按会员昵称查询账号ID (Client.USER, LIKE匹配)
     *
     * @param nickname 会员昵称
     * @return 匹配的账号ID列表, 无匹配返回空列表
     */
    List<Long> queryMemberAccountIdsByNickname(String nickname);

    /**
     * 获取账户多级上级链路
     *
     * @param client    端类型
     * @param accountId 账户ID
     * @return 上级链路结果
     */
    UpIdRes upId(AccountEnum.Client client, Long accountId);

    /**
     * 查询供应商提现限额
     *
     * @param accountId 供应商账户 id
     * @return 限额 (分), 无限制返回 0
     */
    Integer limitAmount(Long accountId);

    /**
     * 创建渠道商
     */
    void registerChannel(ChannelRegisterReq req);

    /**
     * 按账号查微信 openId, 供汇付小程序支付回填
     *
     * @param accountId 账号ID
     * @return openId, 无则 null
     */
    String queryWxOpenId(Long accountId);
}
