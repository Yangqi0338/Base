package com.newzkl.platform.base.biz.order.model.req.query;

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
     * 结算状态
     *
     * @ext 0 待结算 / 1 已结算 / 2 已撤销
     */
    private Integer settleState;
    /**
     * 结算状态集合
     */
    private List<Integer> settleStateList;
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

