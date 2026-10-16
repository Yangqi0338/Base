package com.newzkl.platform.base.biz.order.application.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.AccountApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.ChannelApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.GoodsApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderRelationVO;
import com.newzkl.platform.base.biz.order.facade.model.order.OrderStateVO;
import com.newzkl.platform.base.biz.order.model.dto.*;
import com.newzkl.platform.base.biz.order.model.req.query.DeliverQuery;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.support.api.StoreRPCVO;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

import static com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder.isDev;

/**
 * @author muc_fang
 * @Description:
 * @date 2024/3/129:43
 */
@Service
@RequiredArgsConstructor
public class QueryServiceImpl implements QueryService {

    private final OrderRepository orderRepository;
    private final OrderDomain orderDomain;
    private final ChannelApi channelApi;
    private final RefundRepository refundRepository;
    private final AccountApi accountApi;
    private final GoodsApi goodsApi;

    @Override
    public Page<OrderVO> orderVOList(OrderQuery orderQuery) {
        Page<OrderDTO> orderDTOPage = orderRepository.orderList(orderQuery);
        return TransferUtils.transferPage(orderDTOPage, OrderVO.class);
    }

    @Override
    public Page<SkuOrderVO> skuOrderVOList(SkuOrderQuery orderQuery) {
        Page<SkuOrderDTO> skuOrderDTOPage = orderRepository.skuOrderList(orderQuery);
        return TransferUtils.transferPage(skuOrderDTOPage, SkuOrderVO.class);
    }
    @Override
    public OrderRes orderAggVO(String orderNo) {
        OrderRes orderRes = orderDomain.orderAggVO(orderNo);
        //物流信息
        Map<Long, List<DeliverVO>> deliverMap = this.orderDeliverInfo(orderNo);
        this.buildDeliver(deliverMap, orderRes);
        OrderExt orderExt = Optional.ofNullable(orderRes.getOrderExt()).orElseGet(OrderExt::new);
        Long memberId = orderRes.getMemberId();
        Long channelId = orderRes.getChannelId();

        List<Long> storeIds = Collections.singletonList(channelId);
        List<StoreRPCVO> storeRPCVOS =CollUtil.isNotEmpty(storeIds)? goodsApi.batchQueryStoreInfo(storeIds):Collections.emptyList();
        if (CollUtil.isNotEmpty(storeRPCVOS)){
            StoreRPCVO storeRPCVO = storeRPCVOS.get(0);
            if (storeRPCVO != null){
                orderRes.setStoreName(storeRPCVO.getName());
                orderRes.setStoreHead(storeRPCVO.getLogo());
                orderExt.setStoreName(storeRPCVO.getName());
                orderExt.setStoreHead(storeRPCVO.getLogo());
            }
        }

        List<Long> memberIds = new ArrayList<>();
        memberIds.add(memberId);
        memberIds.add(channelId);
        memberIds = memberIds.stream().distinct().collect(Collectors.toList());
        List<AccountGroupVO> accountGroupVOS =CollUtil.isNotEmpty(memberIds)? accountApi.listAccountByIds(memberIds):Collections.emptyList();
        if (CollUtil.isNotEmpty(accountGroupVOS)){
            Map<Long, AccountGroupVO> accountMap = accountGroupVOS.stream().collect(Collectors.toMap(AccountGroupVO::getId, v -> v));
            AccountGroupVO memberAccount = accountMap.get(orderRes.getSupplierId());
            if (memberAccount != null){
                fillMemberInfo(orderRes, orderExt, memberAccount);
            }
        }

        orderRes.setOrderExt(orderExt);
        if (orderRes.getRefundingCount() != null && orderRes.getRefundingCount() > 0) {
            RefundDTO refundDTO = refundRepository.refundByOrderNo(orderNo);
            orderRes.setRefundState(refundDTO.getRefundState());
            orderRes.setRefundType(refundDTO.getRefundType());
        }
        if (orderRes.getOrderState() == OrderEnum.State.MEMBER_WAIT_PAY) {
            long remainTime = orderRes.getCreateTime().plusMinutes(30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            orderRes.setRemainTime(remainTime);
        }else if (orderRes.getOrderState() == OrderEnum.State.CHANNEL_WAIT_PAY){
            long remainTime;
            if(isDev()){//测试环境7分钟
                remainTime = orderRes.getUpdateTime().plusMinutes(7).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            }else {//生产环境5天
                remainTime = orderRes.getUpdateTime().plusDays(5).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            }
            orderRes.setRemainTime(remainTime);
        }
        return orderRes;
    }

    @Override
    public Page<OrderRes> orderAggVOList(OrderQuery orderQuery) {
        // ========== 1. 处理渠道名称查询：转换为渠道ID列表 ==========
        String channelName = orderQuery.getChannelName();
        if (StrUtil.isNotBlank(channelName)) {
            List<ChannelDTO> channelVOs = channelApi.channelList(null, channelName);

            // 渠道不存在则直接返回空分页
            if (CollUtil.isEmpty(channelVOs)) {
                return new Page<>();
            }
            orderQuery.setChannelIdList(channelVOs.stream().map(ChannelDTO::getId).collect(Collectors.toList()));
        }
        String nickname = orderQuery.getNickname();
        if (StrUtil.isNotBlank(nickname)) {
            List<Long> longs = accountApi.queryMember(nickname);
            if (CollUtil.isEmpty(longs)){
                return new Page<>();
            }
            orderQuery.setMemberIdList(longs);
        }
        
        // Domain 负责订单与 SKU 的基础聚合，application 继续补充跨域展示信息。
        Page<OrderRes> resultPage = orderDomain.orderAggVOList(orderQuery);
        List<OrderRes> aggVOList = resultPage.getRecords();
        if (CollUtil.isEmpty(aggVOList)) {
            return resultPage;
        }

        List<String> orderNoList = aggVOList.stream().map(OrderRes::getOrderNo).collect(Collectors.toList());
        Map<String, Map<Long, List<DeliverVO>>> deliverMap = this.orderDeliverInfo(orderNoList);
        List<Long> memberIds = aggVOList.stream().map(OrderRes::getSupplierId).collect(Collectors.toList());
        List<Long> storeIds = aggVOList.stream().map(OrderRes::getChannelId).distinct().collect(Collectors.toList());
        memberIds.addAll(storeIds);
        memberIds = memberIds.stream().distinct().collect(Collectors.toList());
        List<AccountGroupVO> accountGroupVOS =CollUtil.isNotEmpty(memberIds)? accountApi.listAccountByIds(memberIds):Collections.emptyList();
        Map<Long, AccountGroupVO> accountMap = accountGroupVOS.stream().collect(Collectors.toMap(AccountGroupVO::getId, v -> v));
        List<StoreRPCVO> storeRPCVOS =CollUtil.isNotEmpty(storeIds)? goodsApi.batchQueryStoreInfo(storeIds):Collections.emptyList();
        Map<Long, StoreRPCVO> storeMap = storeRPCVOS.stream().collect(Collectors.toMap(StoreRPCVO::getId, v -> v));
        // ========== 5. 处理交易单聚合的跨域展示信息 ==========
        for (OrderRes aggVO : aggVOList) {
            String orderNo = aggVO.getOrderNo();

            // 5.2 处理交易单扩展信息
            OrderExt orderExt = Optional.ofNullable(aggVO.getOrderExt()).orElseGet(OrderExt::new);
            StoreRPCVO storeRPCVO = storeMap.get(aggVO.getChannelId());
            if (storeRPCVO != null){
                aggVO.setStoreName(storeRPCVO.getName());
                aggVO.setStoreHead(storeRPCVO.getLogo());
                orderExt.setStoreName(storeRPCVO.getName());
                orderExt.setStoreHead(storeRPCVO.getLogo());
            }
            AccountGroupVO memberAccount = accountMap.get(aggVO.getSupplierId());
            if (memberAccount != null){
                fillMemberInfo(aggVO, orderExt, memberAccount);
            }
            aggVO.setOrderExt(orderExt);
            // 5.3 处理退款状态
            if (aggVO.getRefundingCount() != null && aggVO.getRefundingCount() > 0) {
                RefundDTO refundDTO = refundRepository.refundByOrderNo(orderNo);
                aggVO.setRefundState(refundDTO.getRefundState());
                aggVO.setRefundType(refundDTO.getRefundType());
            }
            
            // 5.4 填充物流信息
            buildDeliver(deliverMap.get(orderNo), aggVO);

            // 5.5 处理待支付订单剩余时间
            if (Objects.equals(aggVO.getOrderState(), OrderEnum.State.MEMBER_WAIT_PAY)) {
                long remainTime = aggVO.getCreateTime().plusMinutes(30).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                aggVO.setRemainTime(remainTime);
            }else if (Objects.equals(aggVO.getOrderState(), OrderEnum.State.CHANNEL_WAIT_PAY)){
                long remainTime;
                if(isDev()){//测试环境7分钟
                    remainTime = aggVO.getUpdateTime().plusMinutes(7).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                }else {//生产环境5天
                    remainTime = aggVO.getUpdateTime().plusDays(5).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
                }
                aggVO.setRemainTime(remainTime);
            }

        }

        return resultPage;
    }
    @Override
    public List<String> orderNoList(OrderQuery orderQuery) {
        return orderRepository.orderNoList(orderQuery);
    }
    @Override
    public List<OrderStateVO> accountOrderState(Long accountId, List<String> orderNoList) {
        return orderRepository.accountOrderState(accountId, orderNoList);
    }

    @Override
    public OrderRelationVO orderRelation(String orderNo, Long spuId) {
        return orderRepository.orderRelation(orderNo, spuId);
    }

    @Override
    public Map<Long, List<DeliverVO>> orderDeliverInfo(String orderNo) {
        DeliverQuery deliverQuery = new DeliverQuery();
        deliverQuery.setOrderNo(orderNo);
        List<DeliverVO> deliverVOS = orderRepository.deliverListByQuery(deliverQuery);
        //组装数据
        Map<Long, List<DeliverVO>> deliverVOList = new HashMap<>();
        for (DeliverVO deliverVO : deliverVOS) {
            List<DeliverItemVO> deliverItemVOS = JSONObject.parseArray(deliverVO.getItem(), DeliverItemVO.class);
            for (DeliverItemVO deliverItemVO : deliverItemVOS) {
                if(!deliverVOList.containsKey(deliverItemVO.getSkuId())) {
                    deliverVOList.put(deliverItemVO.getSkuId(), new ArrayList<>());
                    deliverVOList.get(deliverItemVO.getSkuId()).add(deliverVO);
                } else {
                    deliverVOList.get(deliverItemVO.getSkuId()).add(deliverVO);
                }
            }
        }
        return deliverVOList;
    }

    /**
     * 批量查询物流信息
     *
     * @param orderNoList
     * @return
     */
    private Map<String, Map<Long, List<DeliverVO>>> orderDeliverInfo(List<String> orderNoList) {
        DeliverQuery deliverQuery = new DeliverQuery();
        deliverQuery.setOrderNoList(orderNoList);
        List<DeliverVO> deliverVOS = orderRepository.deliverListByQuery(deliverQuery);
        //组装数据 - 先按spuOrderId分组，再按skuId分组
        Map<String, Map<Long, List<DeliverVO>>> result = new HashMap<>();
        for (DeliverVO deliverVO : deliverVOS) {
            String currentOrderNo = deliverVO.getOrderNo();
            // 确保外层Map中存在该spuOrderId的分组
            if (!result.containsKey(currentOrderNo)) {
                result.put(currentOrderNo, new HashMap<>());
            }
            Map<Long, List<DeliverVO>> skuDeliverMap = result.get(currentOrderNo);

            // 内部按skuId分组（保持原有逻辑）
            List<DeliverItemVO> deliverItemVOS = JSONObject.parseArray(deliverVO.getItem(), DeliverItemVO.class);
            for (DeliverItemVO deliverItemVO : deliverItemVOS) {
                if (!skuDeliverMap.containsKey(deliverItemVO.getSkuId())) {
                    skuDeliverMap.put(deliverItemVO.getSkuId(), new ArrayList<>());
                    skuDeliverMap.get(deliverItemVO.getSkuId()).add(deliverVO);
                } else {
                    skuDeliverMap.get(deliverItemVO.getSkuId()).add(deliverVO);
                }
            }
        }
        return result;
    }



    /**
     * 填充物流信息
     */
    private void buildDeliver(Map<Long, List<DeliverVO>> map, OrderRes orderRes) {
        if(map != null) {
            for (SkuOrderVO skuOrderVO : orderRes.getSkuOrderList()) {
                List<DeliverVO> deliverList = map.get(skuOrderVO.getSkuId());
                if (deliverList != null) {
                    skuOrderVO.setDeliverVOList(deliverList);
                }
            }
        }
    }

    /**
     * 会员展示信息填充: orderExt 快照 + OrderVO.member 值对象(平铺出参 memberName/memberImg/memberPhone)
     */
    private void fillMemberInfo(OrderVO orderVO, OrderExt orderExt, AccountGroupVO memberAccount) {
        orderExt.setUserName(memberAccount.getPhone());
        orderExt.setNickName(memberAccount.getNickname());
        orderExt.setMemberHead(memberAccount.getHead());
        OrderAccountInfo member = new OrderAccountInfo();
        member.setName(memberAccount.getNickname());
        member.setImg(memberAccount.getHead());
        member.setPhone(memberAccount.getPhone());
        orderVO.setMember(member);
    }
}
