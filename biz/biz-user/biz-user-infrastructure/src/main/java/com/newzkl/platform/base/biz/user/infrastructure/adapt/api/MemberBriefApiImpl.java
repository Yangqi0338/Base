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
 * {@link MemberBriefApi} 的跨域实现
 *
 * <p>经 {@code AccountFacade} 调 biz-account 的会员资料能力。Base 当前为单体, facade 实现
 * 与本类同上下文, 直接按接口注入即可; 将来拆服务时改为远程 consumer, 本类与领域层零改动。</p>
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