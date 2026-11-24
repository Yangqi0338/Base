package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.market.ChannelDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;

import java.util.List;

/**
 * 渠道商出站端口
 *
 * <p>市场域不直连 account 域实现, 只依赖本端口; 实现落在 {@code biz-market-infrastructure},
 * 内部经 account 域 {@code ChannelFacade} 契约取数, 与
 * {@code com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi} 同口径。</p>
 *
 * @author KC
 */
public interface ChannelApi {

    /**
     * 分页查询渠道商列表
     *
     * <p>分页与过滤(渠道商ID集合 / 名称账号关键字)都在 account 侧完成, 返回的分页对象带总条数;
     * 市场域只按本页渠道商补绑定关系。</p>
     *
     * @param query   筛选条件
     * @return 渠道商分页
     */
    Page<ChannelDTO> channelPage(MarketRelationQuery query);

}
