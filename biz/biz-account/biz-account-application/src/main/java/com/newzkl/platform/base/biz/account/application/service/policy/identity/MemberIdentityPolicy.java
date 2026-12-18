package com.newzkl.platform.base.biz.account.application.service.policy.identity;

import com.newzkl.platform.base.biz.account.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreAccountApi;
import com.newzkl.platform.base.biz.account.domain.adapt.api.StoreAccountCreateReq;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.biz.account.domain.policy.AbsIdentityPolicy;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.model.req.AccountReq;
import com.newzkl.platform.base.biz.account.model.req.IdentityRegisterRes;
import com.newzkl.platform.base.biz.account.model.req.MemberReq;
import com.newzkl.platform.base.biz.account.model.auth.req.IdentityCustomSaveReq;
import com.newzkl.platform.base.common.ddd.model.enums.auth.AuthEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Objects;

/**
 * @author muc_fang
 * @Description: 
 * @date 
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MemberIdentityPolicy extends AbsIdentityPolicy {

    @Autowired
    private UserClientDomain userDomain;

    private final MemberRepository memberRepository;

    private final StoreAccountApi storeAccountApi;

    private final ChannelApi channelApi;

    @Override
    public AccountEnum.Identity support() {
        return AccountEnum.Identity.MEMBER;
    }

    @Override
    public IdentityRegisterRes register(IdentityCustomSaveReq customSaveReq) {
        Long accountId = customSaveReq.getId();
        //注册角色
        MemberReq memberCommand = new MemberReq();
        memberCommand.setId(accountId);
        memberCommand.setChannelId(accountId);
        memberCommand.setOpenId(customSaveReq.getOpenId());
        memberCommand.setUnionId(customSaveReq.getUnionId());
        userDomain.memberSave(memberCommand);

        if (customSaveReq.getChannelSource() == AuthEnum.ChannelSource.STORE) {
            StoreAccountCreateReq binding = new StoreAccountCreateReq();
            binding.setStoreId(customSaveReq.getChannelSourceId());
            binding.setAccountId(accountId);
            storeAccountApi.bindOnRegistration(binding);
        } else if (AccountEnum.Identity.contains(AccountEnum.Identity.CHANNEL, customSaveReq.getInviteIdentityList())) {
            ChannelBaseVO channelBaseVO = channelApi.channelBase(customSaveReq.getInviteAccountId());
            if (Objects.nonNull(channelBaseVO) && CommonEnum.YesOrNo.YES.equals(channelBaseVO.getStorePermission())) {
                StoreAccountCreateReq storeAccountCreateReq = new StoreAccountCreateReq();
                storeAccountCreateReq.setStoreId(accountId);
                storeAccountCreateReq.setAccountId(accountId);
                storeAccountApi.createStoreAccount(storeAccountCreateReq);
            }
        }

        return new IdentityRegisterRes(null, accountId);
    }

    @Override
    public void delete(Long id) {
        // 移除会员身份: 删 member 行
        memberRepository.memberDelete(Collections.singletonList(id));
    }

    @Override
    public void saveByAccount(AccountReq req) {

    }
}
