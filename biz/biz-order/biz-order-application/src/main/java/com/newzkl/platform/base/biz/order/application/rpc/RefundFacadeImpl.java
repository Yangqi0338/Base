package com.newzkl.platform.base.biz.order.application.rpc;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.application.service.RefundService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.SupplierApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.RefundDomain;
import com.newzkl.platform.base.biz.order.facade.OrderFacade;
import com.newzkl.platform.base.biz.order.facade.RefundFacade;
import com.newzkl.platform.base.biz.order.facade.model.api.refund.*;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderRelationRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderRelationVO;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundItemCommand;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.support.api.ReceiveAddressOutVO;
import com.newzkl.platform.base.biz.order.model.support.api.SupplierRefundVO;
import com.newzkl.platform.base.biz.order.model.vo.RefundFreightVO;
import com.newzkl.platform.base.biz.order.model.vo.RefundItemVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.constant.RefundErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.Function;

/**
 * @author fang
 */
@Component
@RequiredArgsConstructor
public class RefundFacadeImpl implements RefundFacade {


    private final RefundDomain refundDomain;
    private final RefundService refundService;
    private final SupplierApi supplierApi;
    private final QueryService queryService;
    private final RefundRepository refundRepository;
    @RpcReference
    private OrderFacade orderFacade;

    @Override
    public Long apiSubmit(ApiRefundSubmitRpcReq rpcReq) {
        ApiRefundSubmitReq refundSubmitReq = rpcReq.getReq();
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOutOrderNo(refundSubmitReq.getOutOrderNo());
        orderQuery.resetQuerySingle();
        String orderNo = CollUtil.getFirst(queryService.orderNoList(orderQuery));
        if(orderNo == null){
            ThrowsException.exception(BaseErrorCode.PARAM, "外部订单号错误");
        }
        if(refundSubmitReq.getSkuList().size() > 1){
            ThrowsException.exception(BaseErrorCode.PARAM, "退款SkuID集合, 目前仅能提交一个SKU");
        }
        RefundCommand refundCommand = TransferUtils.transfer(refundSubmitReq, new Function<ApiRefundSubmitReq, RefundCommand>() {
            @Override
            public RefundCommand apply(ApiRefundSubmitReq refundSubmitReq) {
                RefundCommand refundCommand = new RefundCommand();
                refundCommand.setRefundType(refundSubmitReq.getRefundType());
                refundCommand.setReason(refundSubmitReq.getReason());
                refundCommand.setRemark(refundSubmitReq.getRemark());
                refundCommand.setImages(refundSubmitReq.getImages());
                refundCommand.setOrderNo(orderNo);
                refundCommand.setIdentity(AccountEnum.Identity.CHANNEL);
                refundCommand.setRefundItemCommandList(TransferUtils.transfers(refundSubmitReq.getSkuList(), new Function<ApiRefundSubmitGoodsReq, RefundItemCommand>() {
                    @Override
                    public RefundItemCommand apply(ApiRefundSubmitGoodsReq apiRefundSubmitGoodsReq) {
                        RefundItemCommand refundItemCommand = new RefundItemCommand();
                        refundItemCommand.setSkuId(apiRefundSubmitGoodsReq.getSkuId());
                        return refundItemCommand;
                    }
                }));
                return refundCommand;
            }
        });
        return refundService.refundCreateApi(refundCommand);
    }

    @Override
    public void apiStop(ApiRefundStopRpcReq rpcReq) {
        refundDomain.stopAudit(AccountEnum.Identity.CHANNEL, rpcReq.getChannelId(), rpcReq.getRefundId());
    }

    @Override
    public void apiSubmitFreight(ApiRefundFreightRpcReq rpcReq) {
        ApiRefundFreightReq refundFreightReq = rpcReq.getReq();
        RefundFreightVO refundFreightVO = TransferUtils.transfer(refundFreightReq, new Function<ApiRefundFreightReq, RefundFreightVO>() {
            @Override
            public RefundFreightVO apply(ApiRefundFreightReq refundFreightReq) {
                RefundFreightVO refundFreightVO = new RefundFreightVO();
                refundFreightVO.setRefundId(refundFreightReq.getRefundId());
                refundFreightVO.setFreightCompanyName(refundFreightReq.getFreightCompanyName());
                refundFreightVO.setFreightNo(refundFreightReq.getFreightNo());
                return refundFreightVO;
            }
        });
        refundDomain.submitRefundFreight(refundFreightVO);

    }

    @Override
    public ApiRefundFreightAddressVO apiFreightAddress(ApiRefundFreightAddressRpcQuery rpcQuery) {
        ApiFreightAddressReq refundAddressInfoReq = rpcQuery.getReq();
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOutOrderNo(refundAddressInfoReq.getOutOrderNo());
        List<String> orderNoList = queryService.orderNoList(orderQuery);
        if(ObjectUtil.isEmpty(orderNoList)){
            ThrowsException.exception(BaseErrorCode.PARAM, "外部订单号不存在");
        }
        OrderRelationVO orderRelationVO = orderFacade.orderRelation(OrderRelationRpcQuery.of(orderNoList.get(0), refundAddressInfoReq.getSpuId()));
        if(orderRelationVO == null){
            ThrowsException.exception(BaseErrorCode.PARAM, "SPU_ID错误");
        }
        if(orderRelationVO.getAccountId().intValue() == 1){
            ApiRefundFreightAddressVO outRefundAddress = refundRepository.getOutRefundAddress(orderRelationVO.getId(), refundAddressInfoReq.getSpuId());
            if(outRefundAddress == null){
                ThrowsException.exception(RefundErrorCode.OUT_ADDRESS_NOT_REFUND);
            }
            return outRefundAddress;
        }else {
            SupplierRefundVO supplierRefundVO = supplierApi.supplierRefundVO(orderRelationVO.getAccountId());
            return TransferUtils.transfer(supplierRefundVO.getReceiveAddressVO(), new Function<ReceiveAddressOutVO, ApiRefundFreightAddressVO>() {
                @Override
                public ApiRefundFreightAddressVO apply(ReceiveAddressOutVO receiveAddressVO) {
                    ApiRefundFreightAddressVO apiRefundFreightAddressVO = new ApiRefundFreightAddressVO();
                    apiRefundFreightAddressVO.setShipName(receiveAddressVO.getShipName());
                    apiRefundFreightAddressVO.setShipPhone(receiveAddressVO.getShipPhone());
                    apiRefundFreightAddressVO.setShipArea(receiveAddressVO.getShipArea());
                    apiRefundFreightAddressVO.setShipAddress(receiveAddressVO.getShipAddress());
                    return apiRefundFreightAddressVO;
                }
            });
        }
    }

    @Override
    public List<ApiRefundStateVO> apiRefundState(ApiRefundStateRpcQuery rpcQuery) {
        return refundRepository.accountRefundState(rpcQuery.getChannelId(), rpcQuery.getRefundIdList());
    }

    @Override
    public Page<ApiRefundVO> apiList(ApiRefundListRpcQuery rpcQuery) {
        Long accountId = rpcQuery.getChannelId();
        ApiRefundReq apiRefundReq = rpcQuery.getReq();
        RefundQuery refundQuery = TransferUtils.transfer(apiRefundReq, new Function<ApiRefundReq, RefundQuery>() {
            @Override
            public RefundQuery apply(ApiRefundReq apiRefundReq) {
                RefundQuery refundQuery = new RefundQuery();
                refundQuery.setId(apiRefundReq.getId());
                refundQuery.setIdList(apiRefundReq.getIdList());
                refundQuery.setChannelId(accountId);
                refundQuery.setRefundState(apiRefundReq.getRefundState());
                refundQuery.setRefundType(apiRefundReq.getRefundType());
                refundQuery.setCreateStartTime(apiRefundReq.getCreateBeginTime());
                refundQuery.setCreateEndTime(apiRefundReq.getCreateEndTime());
                refundQuery.setPageNo(apiRefundReq.getPageNo());
                refundQuery.setPageSize(apiRefundReq.getPageSize());
                return refundQuery;
            }
        });
        Page<RefundDTO> refundPageInfo = refundRepository.refundPage(refundQuery);
        return TransferUtils.transferPage(refundPageInfo,ApiRefundVO.class);
    }

    @Override
    public ApiRefundRes apiDetail(ApiRefundDetailRpcQuery rpcQuery) {
        Long refundId = rpcQuery.getRefundId();
        RefundDTO refundDTO = refundRepository.refund(refundId);
        if(refundDTO == null){
            ThrowsException.exception(BaseErrorCode.PARAM, "refundId");
        }
        ApiRefundRes apiRefundRes = new ApiRefundRes();
        apiRefundRes.setRefund(TransferUtils.transfer(refundDTO, ApiRefundVO.class));
        List<RefundItemVO> refundItemVOList = refundDTO.getItem();
        apiRefundRes.setRefundItem(TransferUtils.transfers(refundItemVOList, ApiRefundItemVO.class));
        return apiRefundRes;
    }
}
