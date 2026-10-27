package com.newzkl.platform.base.biz.user.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.AccountFacade;
import com.newzkl.platform.base.biz.account.facade.model.MemberBriefRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.MemberBriefRpcVO;
import com.newzkl.platform.base.biz.user.domain.adapt.api.MemberBriefApi;
import com.newzkl.platform.base.biz.user.domain.adapt.api.MemberBriefVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@link MemberBriefApi} 默认兜底实现
 *
 * @author KC
 */
@Slf4j
@Component
public class MemberBriefApiImpl implements MemberBriefApi {

    @RpcReference
    private AccountFacade accountFacade;

    @Override
    public MemberBriefVO memberBrief(Long accountId) {
        if (accountId == null) {
            return null;
        }
        MemberBriefRpcVO rpcVO = accountFacade.memberBrief(MemberBriefRpcQuery.of(accountId));
        if (rpcVO == null) {
            return null;
        }
        MemberBriefVO vo = new MemberBriefVO();
        vo.setNickname(rpcVO.getNickname());
        vo.setHead(rpcVO.getHead());
        vo.setBackgroundImg(rpcVO.getBackgroundImg());
        return vo;
    }
}