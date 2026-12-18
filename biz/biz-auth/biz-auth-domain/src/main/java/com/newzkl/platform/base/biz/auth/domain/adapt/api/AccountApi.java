package com.newzkl.platform.base.biz.auth.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.IdentityRegisterRpcReq;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public interface AccountApi {
    AccountRpcVO account(AccountEnum.Client client, Long accountId);
    AccountRpcVO account(AccountEnum.Client client, String username);
    AccountRpcVO account(String yqm);

    /**
     * 按凭证查全部端账号
     *
     * <p>client 为空时不限端, 同一 username 可能存在多端账号, 返回全部供登录侧按端优先级择主</p>
     *
     * @param client   端, 可空
     * @param username 登录凭证 (username | phone)
     * @return 账号列表
     */
    List<AccountRpcVO> accountList(AccountEnum.Client client, String username);
    List<AccountRpcVO> loginAccountList(AccountEnum.Client client, String username);

    AccountRpcVO register(List<IdentityRegisterRpcReq> registerRpcReq);

    /**
     * 绑定邀请关系
     *
     * <p>把被邀请账号挂到邀请账号名下, 落邀请树闭包表; 与注册同事务织入,
     * 自邀/成环/重复绑定抛业务异常并随注册一并回滚</p>
     *
     * @param descendantAccountId 被邀请账号ID
     * @param ancestorAccountId   邀请账号ID
     * @return 是否绑定成功
     */
    boolean bindInvite(Long descendantAccountId, Long ancestorAccountId);

    boolean updateLoginTime(AccountEnum.Client client, Long id);

    boolean exists(String newUsername, AccountEnum.Client client);

    boolean accountEdit(AccountRpcVO accountUpdate);

    /**
     * 微信绑定回写: 按身份把 openId/unionId 落到身份表
     *
     * @param identity  身份
     * @param accountId 账号ID
     * @param openId    微信 openId
     * @param unionId   微信 unionId
     * @return 是否回写成功
     */
    boolean bindWx(AccountEnum.Identity identity, Long accountId, String openId, String unionId);

    /**
     * 列出租户员工账号ID
     *
     * <p>用于供应商/渠道商端按租户收敛数据, 传租户内任意登录账号, 返回该租户主账号名下的子账号ID</p>
     *
     * @param client    所属端
     * @param accountId 租户内任意账号ID
     * @return 员工账号ID列表
     */
    List<Long> staffAccountIds(AccountEnum.Client client, Long accountId);
}
