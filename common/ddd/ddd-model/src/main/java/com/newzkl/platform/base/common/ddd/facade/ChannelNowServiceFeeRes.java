package com.newzkl.platform.base.common.ddd.facade;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 渠道商当前服务费
 *
 * @author KC
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChannelNowServiceFeeRes implements Serializable {

    /** 渠道商ID。 */
    private Long channelId;

    /** 平台服务费当前服务费。 */
    private Double platformNowValue;

}
