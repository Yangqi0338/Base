package com.newzkl.platform.base.biz.order.model.req.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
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
    private LocalDate settleDateStart;
    /**
     * 归属结算日区间结束
     */
    private LocalDate settleDateEnd;
    /**
     * 结算场景
     *
     * @ext 0 正向 / 1 反向
     */
    private Integer settleScene;
    /**
     * 是否已结算
     *
     * @ext NO 未结算 / YES 已结算; 二态, 无撤销态
     */
    private CommonEnum.YesOrNo settled;
    /**
     * 是否已结算集合
     */
    private List<CommonEnum.YesOrNo> settledList;
    /**
     * SPU ID
     */
    private Long spuId;
    /**
     * 反向关联键 (售后单ID)
     */
    private Long reverseRef;
    /**
     * 结算单ID
     *
     * <p>【NOTE】为结算类型明细复用本查询而新增: 传值只取该结算单下的待结算订单行, 为空不过滤,
     * 既有调用方不传该字段时行为不变。</p>
     */
    private Long settleRecordId;
}

