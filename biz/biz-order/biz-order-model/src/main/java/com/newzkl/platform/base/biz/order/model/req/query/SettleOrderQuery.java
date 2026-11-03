package com.newzkl.platform.base.biz.order.model.req.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 待结算订单查询
 *
 * @author KC
 */
@Data
public class SettleOrderQuery extends BizPageQuery {
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 交易单号
     */
    private String orderNo;
    /**
     * 归属结算日
     */
    private LocalDate settleDate;
    /**
     * 归属结算日区间开始
     */
    private LocalDate[] settleDates;
    /**
     * 结算场景
     */
    private SettleEnum.Scene settleScene;
    /**
     * 是否已结算
     */
    private CommonEnum.YesOrNo settled;
    /**
     * SPU ID
     */
    private Long spuId;
    /**
     * 结算单ID
     */
    private Long settleRecordId;
}

