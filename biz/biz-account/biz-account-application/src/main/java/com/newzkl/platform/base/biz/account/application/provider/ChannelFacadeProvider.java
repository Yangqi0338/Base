package com.newzkl.platform.base.biz.account.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.application.service.AccountService;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelOutVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelPageRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelRpcQuery;
import com.newzkl.platform.base.biz.account.model.assembler.identity.ChannelAssembler;
import com.newzkl.platform.base.biz.account.model.dto.ChannelDTO;
import com.newzkl.platform.base.biz.account.model.req.AdminRegisterIdentityReq;
import com.newzkl.platform.base.biz.account.model.req.ChannelQuery;
import com.newzkl.platform.base.biz.account.model.vo.ChannelVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code OperatorFacade} 的本域实现
 *
 * @author KC
 */
@Slf4j
@Component

public class ChannelFacadeProvider implements ChannelFacade {

    @Autowired
    private  ChannelClientDomain channelClientDomain;

    @Autowired
    private AccountService accountService;

    @Override
    public Long createChannelAccount(String phone, String nickname) {
        AdminRegisterIdentityReq req = new AdminRegisterIdentityReq();
        req.setPhone(phone);
        req.setNickname(nickname);
        req.setIdentity(AccountEnum.Identity.CHANNEL);
        return accountService.identityCreate(req);
    }

    @Override
    public List<ChannelOutVO> channelList(ChannelRpcQuery query) {
        ChannelQuery channelQuery = TransferUtils.transfer(query, ChannelQuery.class);
        channelQuery.resetQueryList();
        List<ChannelVO> channelVOS = channelClientDomain.channelPageList(channelQuery).getRecords();
        return TransferUtils.transfers(channelVOS, ChannelOutVO.class);
    }


    @Override
    public ChannelBaseVO channelBase(ChannelBaseRpcQuery query) {
        Long channelId = query.getChannelId();
        ChannelDTO channelDTO = channelClientDomain.channelBase(channelId);
        return TransferUtils.transfer(channelDTO, ChannelBaseVO.class);
    }

    @Override
    public ChannelPageRpcVO channelPage(ChannelRpcQuery query) {
        ChannelQuery channelQuery = TransferUtils.transfer(query, ChannelQuery.class);
        Page<ChannelVO> channelPage = channelClientDomain.channelPageList(channelQuery);
        ChannelPageRpcVO page = new ChannelPageRpcVO();
        page.setTotal(channelPage.getTotal());
        page.setRecords(TransferUtils.transfers(channelPage.getRecords(), ChannelOutVO.class));
        return page;
    }
}
