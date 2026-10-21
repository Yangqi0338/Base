package com.newzkl.platform.base.biz.order.model.req.query;


import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
* 结算记录表
* @author fang
*/
@Data
public class SettleRecordQuery extends BizPageQuery {
    /**
     * 供应商ID
     */
    private Long supplierId;
    /**
     * 归属结算日期
     */
    private LocalDate settleDate;
    /**
     * 结算单类型
     *
     * @ext 0 正常结算单 / 1 反向结算单
     */
    private Integer recordType;
}
