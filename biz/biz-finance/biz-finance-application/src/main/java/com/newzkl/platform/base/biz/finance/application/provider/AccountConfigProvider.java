package com.newzkl.platform.base.biz.finance.application.provider;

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

    /**
     * 查询渠道商配置(含选品范围)
     *
     * <p>出参 {@code palletScope} 随整行映射带出, 供 market 域读取真实选品范围;
     * 配置行不存在时返回 null, 由调用方按 {@code ALL_PLATFORM} 兜底。</p>
     *
     * @param query 渠道商配置查询入参
     * @return 渠道商配置; 不存在返回 null
     */
    @Override
    public ChannelConfigRes queryChannelConfig(ChannelConfigRpcQuery query) {
        Long channelId = query.getChannelId();
        ConfigChannelVO channelConfigVO = configChannelRepository.queryChannelConfig(channelId);
        return TransferUtils.transfer(channelConfigVO, ChannelConfigRes.class);
    }

    @Override
    public void saveChannelChargeConfig(ChargeConfigChannelReq req) {
        ConfigChannelVO channelVO = TransferUtils.transfer(req, ConfigChannelVO.class);
        if (req.getPlatformConfig() != null) {
            channelVO.setPlatformConfig(JSONUtil.toJsonStr(req.getPlatformConfig()));
        }
        configChannelRepository.saveChannelConfig(channelVO);
    }
}
