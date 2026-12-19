package com.newzkl.platform.base.biz.order.domain.adapt.api;


import com.newzkl.platform.base.biz.order.model.dto.ChannelDTO;
import com.newzkl.platform.base.common.ddd.facade.ChannelNowServiceFeeRes;

import java.util.List;
import java.util.Map;

/**
 * 渠道商出站端口
 *
 * @author KC
 */
public interface ChannelApi {

    /**
     * 按条件查询渠道商列表
     */
    List<ChannelDTO> channelList(List<Long> idList, String channelName);

    /**
     * 批量查询渠道商名称
     *
     * @param channelIdList 渠道商ID列表
     * @return 渠道商ID到名称的映射, 查不到的ID不在结果中
     */
    Map<Long, String> channelNameMap(List<Long> channelIdList);

    /**
     * 查询渠道商当前服务费
     *
     * @param channelId 渠道商账户ID
     * @return 当前服务费, 未接入外部实现时为 null
     */
    ChannelNowServiceFeeRes queryNowServiceFee(Long channelId);
}
