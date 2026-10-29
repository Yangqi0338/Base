package com.newzkl.platform.base.biz.finance.model.account.req;

import lombok.Data;


import lombok.EqualsAndHashCode;
import java.util.List;


import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
/**
 * 渠道商配置查询条件
 *
 * <p>对应配置表 config_channel: 单渠道商与渠道商集合两种口径由 {@code ConfigChannelDAO#getLw} 统一构建。</p>
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ConfigChannelQuery extends QuerySupport {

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
