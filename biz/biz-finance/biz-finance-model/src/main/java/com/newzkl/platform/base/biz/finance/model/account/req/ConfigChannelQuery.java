package com.newzkl.platform.base.biz.finance.model.account.req;

import lombok.Data;

import java.util.List;

/**
 * 渠道商配置查询条件
 *
 * <p>对应配置表 config_channel: 单渠道商与渠道商集合两种口径由 {@code ConfigChannelDAO#getLw} 统一构建。</p>
 *
 * @author KC
 */
@Data
public class ConfigChannelQuery {

    /**
     * 渠道商ID
     *
     * <p>channelIdList 为 null 时按单值等值匹配。</p>
     */
    private Long channelId;

    /**
     * 渠道商ID集合
     *
     * <p>非 null 时按集合匹配, 并忽略 channelId。</p>
     */
    private List<Long> channelIdList;

}
