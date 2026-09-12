package com.newzkl.platform.base.biz.market.model.query.market;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 市场-渠道商关联关系分页查询
 *
 * <p>查询条件与 {@link com.newzkl.platform.base.biz.market.model.req.market.MarketUserReq} 同口径
 * (市场ID + 绑定身份 + 渠道商ID集合 + 渠道商关键字), 另加通用分页参数。</p>
 *
 * <p>分页与关键字过滤按渠道商列表在账号侧完成(aggPage 的 {@code identity=CHANNEL} 口径),
 * 市场侧只补该市场的绑定关系: 与市场已有关联的带绑定信息, 无关联的同样返回(未绑定),
 * 供前端在关联页直接做绑定/解绑。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MarketChannelRelationPageQuery extends PageQuery {

    /**
     * 市场id
     */
    private Long marketId;

    /**
     * 绑定身份类型
     *
     * @ext 为空时不限绑定身份
     */
    private AccountEnum.Identity bindType;

    /**
     * 渠道商账号ID集合
     */
    private List<Long> userIds;

    /**
     * 渠道商模糊搜索名称
     */
    private String channelName;

}
