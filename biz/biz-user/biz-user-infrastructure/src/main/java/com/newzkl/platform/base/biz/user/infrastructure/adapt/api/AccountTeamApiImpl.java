package com.newzkl.platform.base.biz.user.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.AccountRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.InviteePageRpcVO;
import com.newzkl.platform.base.biz.user.domain.adapt.api.AccountTeamApi;
import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteePageRes;
import com.newzkl.platform.base.biz.user.model.team.res.TeamInviteeRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Objects;

/**
 * {@link AccountTeamApi} 默认实现
 *
 * <p>经 {@link AccountFacade} 调 biz-account, 直推/间推明细与账号信息各走对应契约</p>
 *
 * @author noah
 */
@Slf4j
@Component
public class AccountTeamApiImpl implements AccountTeamApi {

    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public TeamInviteePageRes inviteePage(Long inviterAccountId, boolean secondLevel, Integer pageNo, Integer pageSize) {
        if (inviterAccountId == null) {
            return emptyPage();
        }
        InviteePageRpcVO rpcVO = accountFacade.inviteePage(
                InviteePageRpcQuery.of(inviterAccountId, pageNo, pageSize, secondLevel));
        if (Objects.isNull(rpcVO)) {
            return emptyPage();
        }
        TeamInviteePageRes res = new TeamInviteePageRes();
        res.setTotal(rpcVO.getTotal());
        res.setList(TransferUtils.transfers(rpcVO.getList(), TeamInviteeRes.class));
        return res;
    }

    @Override
    public Long inviteAccountId(Long accountId) {
        return accountInfo(accountId).getInviteAccountId();
    }

    @Override
    public String nickname(Long accountId) {
        return accountInfo(accountId).getNickname();
    }

    /**
     * 按账号ID查账号信息
     *
     * @param accountId 账号ID
     * @return 账号信息, 入参空或账号不存在返回空对象 (字段取值 null)
     */
    private AccountRpcVO accountInfo(Long accountId) {
        if (accountId == null) {
            return new AccountRpcVO();
        }
        AccountRpcQuery query = new AccountRpcQuery();
        query.setId(accountId);
        AccountRpcVO account = accountFacade.accountInfo(query);
        return Objects.isNull(account) ? new AccountRpcVO() : account;
    }

    /**
     * 空分页结果
     *
     * @return total 为 0 列表为空的分页出参
     */
    private TeamInviteePageRes emptyPage() {
        TeamInviteePageRes res = new TeamInviteePageRes();
        res.setTotal(0L);
        res.setList(TransferUtils.transfers(Collections.emptyList(), TeamInviteeRes.class));
        return res;
    }
}
