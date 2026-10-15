package com.newzkl.platform.base.biz.finance.application.provider;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.ConfigChannelRepository;
import com.newzkl.platform.base.biz.finance.facade.AccountConfigFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRes;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRpcQuery;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigChannelVO;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * @author niu
 * @description:
 * @date 2024/1/22 15:12
 */
@Component
@RequiredArgsConstructor
public class AccountConfigProvider implements AccountConfigFacade {

    private final ConfigChannelRepository configChannelRepository;

    @Override
    public ChannelConfigRes queryChannelConfig(ChannelConfigRpcQuery query) {
        Long channelId = query.getChannelId();
        ConfigChannelVO channelConfigVO = configChannelRepository.queryChannelConfig(channelId);
        return BeanUtil.copyProperties(channelConfigVO, ChannelConfigRes.class);
    }

    @Override
    public void saveChannelChargeConfig(ChargeConfigChannelReq req) {
        ConfigChannelVO channelVO = TransferUtils.transfer(req, ConfigChannelVO.class);
        channelVO.setPlatformConfig(JSONUtil.toJsonStr(req.getPlatformConfig()));
        configChannelRepository.saveChannelConfig(channelVO);
    }
}
