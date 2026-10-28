package com.newzkl.platform.base.biz.account.model.pack.query;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 入会礼包订单分页查询
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PackOrderQuery extends BizPageQuery {

    /**
     * 订单状态
     * @ext (0,新订单),(2,待支付),(4,待发货),(6,已发货),(8,已收货),(10,已完成),(-1,已关闭)
     */
    private Integer state;

    /**
     * 礼包商品ID
     */
    private Long packId;

    /**
     * 礼包类型
     * @ext 角色 ID
     */
    private Integer packType;
}
