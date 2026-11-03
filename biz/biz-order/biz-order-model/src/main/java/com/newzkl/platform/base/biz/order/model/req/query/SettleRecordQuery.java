package com.newzkl.platform.base.biz.order.model.req.query;


import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.SettleEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
* 结算记录表
* @author KC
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
     */
    private SettleEnum.RecordType recordType;
    /**
     * 是否已结算
     */
    private CommonEnum.YesOrNo settled;
}
