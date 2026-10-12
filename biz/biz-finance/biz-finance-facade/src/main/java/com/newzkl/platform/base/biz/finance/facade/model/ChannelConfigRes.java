package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author niu
 * @description: 渠道商服务费VO
 * @date 2024/1/22 15:06
 */
@Data
public class ChannelConfigRes {

    private Long channelId;

    /**
     * 平台服务费配置
     */
    private String platformConfig;

    /**
     * 运营商服务费配置
     */
    private String operatorConfig;

    /**
     * 平台服务费当前服务费
     */
    private Double platformNowValue;

    /**
     * 运营商服务费当前服务费
     */
    private Double operatorNowValue;

    /**
     * 选品范围
     */
    private ChannelEnum.PalletScope palletScope;

    /**
     * 更新时间
     */
    private LocalDateTime alterTime;

    public static ChannelConfigRes init(Long channelId) {
        ChannelConfigRes configVO = new ChannelConfigRes();
        configVO.doInit(channelId);
        return configVO;
    }

    public void doInit(Long channelId) {
        this.channelId = channelId;
        this.platformConfig = "{}";
        this.operatorConfig = "{}";
        this.platformNowValue = 0.0;
        this.operatorNowValue = 0.0;
        this.palletScope = ChannelEnum.PalletScope.ALL_PLATFORM;
        this.alterTime = LocalDateTime.now();
    }
}
