package com.newzkl.platform.base.biz.market.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.query.market.MarketChannelRelationPageQuery;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketChannelRelationVO;

/**
 * 市场-渠道商关联关系应用服务
 *
 * <p>承接跨域编排: 先分页取渠道商列表(account 域出站端口), 再取本页渠道商在本域的绑定关系,
 * 组合成一行一渠道商的关联关系, 使入口只做参数装配。</p>
 *
 * @author KC
 */
public interface MarketChannelRelationService {

    /**
     * 分页查询市场与渠道商的关联关系
     *
     * <p>分页骨架与总条数取自渠道商列表, 每行补该市场对该渠道商的绑定关系。</p>
     *
     * @param query 查询条件(市场ID + 绑定身份 + 渠道商ID集合 + 渠道商关键字 + 分页)
     * @return 关联关系分页; 已绑定行带绑定信息, 未绑定行 {@code bound=false}
     */
    Page<MarketChannelRelationVO> queryMarketChannelPage(MarketChannelRelationPageQuery query);

}
