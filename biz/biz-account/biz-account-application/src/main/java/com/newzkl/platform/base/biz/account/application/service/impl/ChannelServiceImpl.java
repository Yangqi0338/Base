package com.newzkl.platform.base.biz.account.application.service.impl;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.account.application.service.AccountService;
import com.newzkl.platform.base.biz.account.application.service.ChannelService;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.model.assembler.RegisterAssembler;
import com.newzkl.platform.base.biz.account.model.req.AdminRegisterIdentityReq;
import com.newzkl.platform.base.biz.account.model.req.ChannelReq;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 渠道商应用服务实现
 *
 * @author KC
 */
@Service("accountChannelService")
@RequiredArgsConstructor
public class ChannelServiceImpl implements ChannelService {

    private final ChannelClientDomain channelClientDomain;
    private final AccountService accountService;
    private final RegisterAssembler registerAssembler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long channelSave(ChannelReq channelReq) {
        if (channelReq.getId() == null) {
            // 新增模式：调用注册服务创建账号
            ThrowsException.isTrue(StrUtil.isBlank(channelReq.getPhone()), BaseErrorCode.PARAM, "手机号不能为空");
            ThrowsException.isTrue(StrUtil.isBlank(channelReq.getNickname()), BaseErrorCode.PARAM, "昵称不能为空");

            // 转换并调用注册服务
            AdminRegisterIdentityReq adminRegisterReq = registerAssembler.channelReq2AdminReq(channelReq);
            adminRegisterReq.setState(AccountEnum.State.ENABLE);
            adminRegisterReq.setIdentity(AccountEnum.Identity.CHANNEL);
            Long id = accountService.identityCreate(adminRegisterReq);
            channelReq.setId(id);
        }
        // 更新渠道商信息
        channelClientDomain.channelEdit(channelReq);
        return channelReq.getId();
    }
}
