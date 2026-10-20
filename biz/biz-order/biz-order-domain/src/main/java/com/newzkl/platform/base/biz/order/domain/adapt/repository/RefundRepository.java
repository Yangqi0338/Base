package com.newzkl.platform.base.biz.order.domain.adapt.repository;



import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundFreightAddressVO;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.ApiRefundStateVO;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.res.OrderRefundRes;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;

import java.util.List;

/**
* 售后单
* @author fang
*/
public interface RefundRepository {
    /**
     * 售后单-创建
     * @param refund
     * @return
     */
    Long refundSave(RefundDTO refund);
    /**
     * 售后单-修改
     * @param refund
     */
    int refundUpdate(RefundDTO refund);
    /**
     * 售后单-实体
     * @param refundId
     * @return
     */
    RefundDTO refund(Long refundId);

    /**
     * 根据交易单号查询售后单详情
     * @param orderNo 交易单号
     * @return 售后单
     */
    RefundDTO refundByOrderNo(String orderNo);

    /**
     * 售后单-值对象列表
     * @param refundQuery
     * @return
     */
    Page<RefundDTO> refundPage(RefundQuery refundQuery);
    /**
     * 售后状态变更
     *
     * @param refundEdit 待修改的售后实体
     * @param refundId
     * @param sourceState
     * @param toState
     * @return
     */
    int updateState(RefundDTO refundEdit, Long refundId, RefundEnum.State sourceState, RefundEnum.State toState);
    /**
     * 售后状态修改 加改来源状态
     * @param refundId
     * @param sourceState
     * @param toState
     */
    int updateState(Long refundId, RefundEnum.State sourceState, RefundEnum.State toState);
    /**
     *
     * @param accountId
     * @param refundIdList
     * @return
     */
    List<ApiRefundStateVO> accountRefundState(Long accountId, List<Long> refundIdList);

    /**
     * SPU售后统计
     * @param orderNo 交易单号
     * @param spuIds 商品ID列表
     * @return SPU 维度售后统计
     */
    List<OrderRefundRes> orderRefundResList(String orderNo, List<Long> spuIds);

    Page<RefundDTO> page(RefundQuery refundQuery);

    ApiRefundFreightAddressVO getOutRefundAddress(Long orderId, Long spuId);

    /**
     * 根据会员ID统计售后中的订单总数
     *
     * @param orderQuery 查询条件
     * @return 售后中订单总数
     */
    Integer countTotalRefunding(OrderQuery orderQuery);

    /**
     * 售后单-按查询条件计数
     *
     * <p>条件可含供应商({@code supplierId})、售后状态集合({@code refundStateList})等</p>
     *
     * @param refundQuery 查询条件
     * @return 命中售后单数
     */
    Integer countRefund(RefundQuery refundQuery);
}
