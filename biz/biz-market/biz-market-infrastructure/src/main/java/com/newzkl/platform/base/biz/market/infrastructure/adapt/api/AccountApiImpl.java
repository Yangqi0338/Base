package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountIdRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteChainRpcQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 账号域出站端口实现 (调用 biz-account 域)
 *
 * @author noah
 */
@Service("marketAccountApi")
public class AccountApiImpl implements AccountApi {

    @RpcReference
    private AccountFacade accountFacade;

    /**
     * 按账号ID查祖先链 (pid_list 字符串口径)
     *
     * @ext 已被 {@link #ancestorChain(Long, int)} (邀请树实时链) 取代, 按 S3 原样保留仅摘除主链调用, 不删
     */
    @Deprecated
    @Override
    public String pidListByAccountId(Long accountId) {
        if (accountId == null) {
            return null;
        }
        // 分佣只发生在 C 端会员邀请链, 固定 USER 端
        AccountGroupVO account = accountFacade.accountInfo(AccountIdRpcQuery.of(AccountEnum.Client.USER, accountId));
        return account == null ? null : account.getPidList();
    }

    /**
     * 按账号ID查邀请树祖先链, 经 facade inviteChain 实时查树
     */
    @Override
    public List<Long> ancestorChain(Long accountId, int maxDepth) {
        if (accountId == null) {
            return List.of();
        }
        return accountFacade.inviteChain(InviteChainRpcQuery.of(accountId, maxDepth));
    }
}
