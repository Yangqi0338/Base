package com.newzkl.platform.base.biz.account.application.provider;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.account.domain.service.ChannelClientDomain;
import com.newzkl.platform.base.biz.account.facade.ChannelFacade;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.ChannelBaseVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelOutVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelPageRpcVO;
import com.newzkl.platform.base.biz.account.facade.model.ChannelRpcQuery;
import com.newzkl.platform.base.biz.account.model.assembler.identity.ChannelAssembler;
import com.newzkl.platform.base.biz.account.model.dto.ChannelDTO;
import com.newzkl.platform.base.biz.account.model.req.ChannelQuery;
import com.newzkl.platform.base.biz.account.model.vo.ChannelVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code OperatorFacade} 的本域实现
 *
 * <p>对等旧 {@code com.zkl.scm.user.application.rpc.OperatorFacadeImpl} —— 旧版是
 * Dubbo provider (`@DubboService`), Base 当前为单体 (全域同一 Spring 上下文),
 * 故以普通 {@code @Service} 暴露, 调用方直接注入接口。将来拆服务时只需在此类加
 * provider 注解, 调用方零改动。</p>
 *
 * @author KC
 */
@Slf4j
@Component

public class ChannelFacadeProvider implements ChannelFacade {

    @Autowired
    private  ChannelClientDomain channelClientDomain;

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
