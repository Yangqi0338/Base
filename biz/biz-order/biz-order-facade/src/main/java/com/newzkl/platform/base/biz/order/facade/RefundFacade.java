package com.newzkl.platform.base.biz.order.facade;



import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.*;

import java.util.List;

/**
 * @author niu
 * @description: 售后facade
 * @date 2023/4/28 10:54
 */
public interface RefundFacade {

    /**
     * API-售后申请
     *
     * @param rpcReq 渠道商ID(鉴权上下文) + 售后申请参数
     * @return 售后单ID
     */
    Long apiSubmit(ApiRefundSubmitRpcReq rpcReq);

    /**
     * API-售后撤销
     *
     * @param rpcReq 渠道商ID(鉴权上下文) + 售后单ID
     */
    void apiStop(ApiRefundStopRpcReq rpcReq);

    /**
     * API-提交退货物流
     *
     * @param rpcReq 渠道商ID(鉴权上下文) + 退货物流参数
     */
    void apiSubmitFreight(ApiRefundFreightRpcReq rpcReq);

    /**
     * API-退货地址
     *
     * @param rpcQuery 渠道商ID(鉴权上下文) + 退货地址查询参数
     * @return 退货地址
     */
    ApiRefundFreightAddressVO apiFreightAddress(ApiRefundFreightAddressRpcQuery rpcQuery);

    /**
     * API-售后状态
     *
     * @param rpcQuery 渠道商ID(鉴权上下文) + 售后单ID列表
     * @return 售后状态列表
     */
    List<ApiRefundStateVO> apiRefundState(ApiRefundStateRpcQuery rpcQuery);

    /**
     * API-售后列表
     *
     * @param rpcQuery 渠道商ID(鉴权上下文) + 售后列表查询参数
     * @return 售后分页
     */
    Page<ApiRefundVO> apiList(ApiRefundListRpcQuery rpcQuery);

    /**
     * API-售后详情
     *
     * @param rpcQuery 渠道商ID(鉴权上下文) + 售后单ID
     * @return 售后详情
     */
    ApiRefundRes apiDetail(ApiRefundDetailRpcQuery rpcQuery);
}
