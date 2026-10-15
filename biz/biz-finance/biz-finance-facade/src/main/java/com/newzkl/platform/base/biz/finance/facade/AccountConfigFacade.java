package com.newzkl.platform.base.biz.finance.facade;



import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRes;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelConfigRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;

/**
 * @author niu
 * @description: 账户财务配置
 * @date 2024/1/22 14:49
 */
public interface AccountConfigFacade {

    /**
     * 查询渠道商服务费配置
     *
     * @param query 查询入参(渠道商账号ID)
     * @return 渠道商服务费配置, 未配置时为 null
     */
    ChannelConfigRes queryChannelConfig(ChannelConfigRpcQuery query);

    void saveChannelChargeConfig(ChargeConfigChannelReq req);
}
