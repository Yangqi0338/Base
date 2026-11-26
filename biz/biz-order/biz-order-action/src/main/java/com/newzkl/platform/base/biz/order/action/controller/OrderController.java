package com.newzkl.platform.base.biz.order.action.controller;

import com.newzkl.platform.base.biz.order.application.service.OrderTagViewService;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.action.cmd.OrderCmd;
import com.newzkl.platform.base.biz.order.application.service.CommitOrder;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.model.req.*;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.res.OrderCreateRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderRes;
import com.newzkl.platform.base.biz.order.model.vo.OrderStateCountVO;
import com.newzkl.platform.base.common.core.logistics.LogisticsCompany;
import com.newzkl.platform.base.common.core.logistics.LogisticsMethod;
import com.newzkl.platform.base.common.core.logistics.LogisticsTrack;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.req.CodeCommand;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import com.newzkl.platform.base.common.ddd.action.evidence.ChainEvidenceView;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import com.newzkl.platform.base.common.ddd.action.auth.RoleLimit;
import com.newzkl.platform.base.common.ddd.facade.PayBaseResult;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * 交易-订单
 *
 * @author KC
 */
@RestController
@RequestMapping("/sale/order")
@FuncPermission("订单管理")
public class OrderController {

    @Autowired
    private OrderService orderService;
    @Autowired
    private OrderDomain orderDomain;

    @Autowired
    private QueryService queryService;

    @Autowired
    private CommitOrder commitOrder;
    @Autowired
    private OrderTagViewService tagViewService;

    /**
     * C端下单
     *
     * <p>出参按首行商品 spuId 注入商品审核链存证 chain 对象</p>
     *
     * @param orderCreate
     * @return
     */
    @ChainEvidenceView
    @PostMapping("memberCreateOrder")
    @FuncPermission("C端下单")
    public PlatformResult<OrderCreateRes> memberCreateOrder(@Validated @RequestBody OrderCmd.OrderCreate orderCreate) {
        MemberOrderCreateCommand memberOrderCreateCommand = Optional.ofNullable(orderCreate.getMemberOrderCreateCommand()).orElse(new MemberOrderCreateCommand());
        memberOrderCreateCommand.setAccountId(SecurityUtils.getAccountId());
        memberOrderCreateCommand.setUserName(SecurityUtils.getUsername());
        memberOrderCreateCommand.setNickName(SecurityUtils.getInfo().getNickname());
        return PlatformResult.success(tagViewService.view(commitOrder.createMemberPrePayOrder(
                orderCreate.getOrderCreateCommand(), memberOrderCreateCommand)));
    }

    /**
     * C端消费者 查询预提交订单
     *
     * <p>出参按首行商品 spuId 注入商品审核链存证 chain 对象</p>
     *
     * @param command 支付请求参数
     * @return 支付结果
     */
    @ChainEvidenceView
    @PostMapping("getOrderCreateRes")
    public PlatformResult<OrderCreateRes> getOrderCreateResByRedis(@RequestBody @Validated MemberOrderCreateCommand command) {
        command.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(tagViewService.view(commitOrder.getOrderCreateResByRedis(command)));
    }

    /**
     * C端消费者提交订单
     *
     * @param command 支付请求参数
     * @return 支付结果
     */
    @PostMapping("commitMemberPayment")
    @FuncPermission("提交订单")
    public PlatformResult<OrderRes> commitMemberPrePayOrder(@RequestBody @Validated CommitMemberOrderCommand command) {
        command.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(tagViewService.view(commitOrder.commitMemberPrePayOrder(command)));
    }


    /**
     * C端消费者支付
     *
     * @param command 支付请求参数
     * @return 支付结果
     */
    @PostMapping("memberPayment")
    @FuncPermission("C端支付")
    public PlatformResult<PayBaseResult> consumerPayment(@RequestBody @Validated PayMemberOrderCommand command) {

        return PlatformResult.success(commitOrder.memberPayOrder(command));
    }

    /**
     * C端订单变更收货地址
     *
     * @param command
     * @return
     */
    @PostMapping("changeOrderShip")
    @FuncPermission("变更收货地址")
    public PlatformResult<Boolean> changeOrderShip(@RequestBody @Validated OrderShipCommand command) {
        command.setAccountId(SecurityUtils.getAccountId());
        return PlatformResult.success(commitOrder.changeOrderShip(command));
    }

    /**
     * C端取消订单
     *
     * @param command 订单ID
     * @return
     */
    @PostMapping("memberCancelOrder")
    @FuncPermission("C端取消订单")
    public PlatformResult<Void> memberCancelOrder(@Validated @RequestBody MemberCancelOrderCommand command) {
        orderDomain.cancelOrder(command.getOrderNo(), command.getCancelReason());
        return PlatformResult.success();
    }

    /**
     * C端确认收货
     *
     * @param orderNo 订单ID
     * @return
     */
    @PostMapping("memberConfirmOrder")
    @FuncPermission("C端确认收货")
    public PlatformResult<Void> memberConfirmOrder(@RequestParam("orderNo") String orderNo) {
        orderService.receiveSkuOrder(orderNo, null);
        return PlatformResult.success();
    }

    /**
     * C端删除订单
     *
     * <p>仅会员可调用, 按订单号 + 当前会员ID 置 show_del_flag=NO; 只隐藏会员端列表,
     * 后台/渠道商/供应商与订单状态均不受影响</p>
     *
     * @param command 交易单号
     * @return 空结果
     */
    @PostMapping("memberDeleteOrder")
    @FuncPermission("C端删除订单")
    @RoleLimit(value = AccountEnum.Identity.MEMBER)
    public PlatformResult<Void> memberDeleteOrder(@Validated @RequestBody CodeCommand command) {
        orderDomain.memberDeleteOrder(command.getCode());
        return PlatformResult.success();
    }

    /**
     * C端再来一单
     *
     * @param command 订单ID
     * @return
     */
    @PostMapping("createOrderAgain")
    @FuncPermission("再来一单")
    public PlatformResult<OrderCreateRes> createOrderAgain(@Validated @RequestBody CodeCommand command) {
        return PlatformResult.success(tagViewService.view(commitOrder.createOrderAgain(command.getCodeList())));
    }

    /**
     * 渠道商取消交易单
     *
     * @param command 交易单ID
     * @return
     */
    @PostMapping("channelCancelOrder")
    @FuncPermission("渠道商取消交易单")
    public PlatformResult<Void> channelCancelOrder(@Validated @RequestBody CodeCommand command) {
        orderDomain.channelCancelOrder(command.getCode(), "门店主动取消订单");
        return PlatformResult.success();
    }

    /**
     * 交易单分页
     *
     * @param orderQuery 交易单查询条件
     * @return 交易单聚合分页
     */
    @ChainEvidenceView
    @PostMapping("orderPage")
    public PlatformResult<Page<OrderRes>> orderPage(@RequestBody OrderQuery orderQuery) {
        boolean b = appendOrderQuery(orderQuery);
        if (!b) {
            return PlatformResult.success(new Page<>());
        }
        Page<OrderRes> listOrder = queryService.orderAggVOList(orderQuery);
        return PlatformResult.success(tagViewService.view(listOrder));
    }

    /**
     * 交易单详情
     *
     * @param orderNo 交易单号
     * @return 交易单聚合
     */
    @GetMapping("orderVO")
    public PlatformResult<OrderRes> orderVO(@RequestParam("orderNo") String orderNo) {
        OrderRes orderRes = queryService.orderAggVO(orderNo);
        return PlatformResult.success(tagViewService.view(orderRes));
    }

    /**
     * 交易单余额支付
     *
     * @param command
     * @return
     */
    @PostMapping("orderBalancePay")
    @FuncPermission("交易单余额支付")
    public PlatformResult<Void> orderBalancePay(@RequestBody CodeCommand command) {
        if (AccountEnum.Identity.CHANNEL == SecurityUtils.getIdentity()
                || AccountEnum.Identity.MMT_CHANNEL == SecurityUtils.getIdentity()) {
            orderService.orderBalancePay(SecurityUtils.getIdentity(), SecurityUtils.getAccountId(),
                    command.getCodeList().toArray(new String[0]));
        }
        return PlatformResult.success();
    }

    /**
     * 交易单直接支付(渠道商对 C 端待付款订单直接确认支付, 跳过采购金扣减)
     */
    @PostMapping("orderDirectPay")
    @FuncPermission("交易单直接支付")
    @ApiPending
    public PlatformResult<Void> orderDirectPay(@RequestBody CodeCommand command) {
        if (AccountEnum.Identity.CHANNEL == SecurityUtils.getIdentity()) {
            orderService.orderDirectPay(command.getCode());
        }
        return PlatformResult.success();
    }

    private boolean appendOrderQuery(OrderQuery orderQuery) {
        Long accountId = SecurityUtils.getAccountId();
        AccountEnum.Identity identity = SecurityUtils.getIdentity();
        if (AccountEnum.Identity.CHANNEL == identity) {
            orderQuery.setChannelId(accountId);
            if (OrderEnum.OrderType.MEMBER == orderQuery.getOrderType() && orderQuery.getStoreId() == null) {
                orderQuery.setStoreId(accountId);
            }
        } else if (AccountEnum.Identity.PLATFORM == identity) {
            orderQuery.setSpuChannelType(null);
        } else if (AccountEnum.Identity.SUPPLIER == identity) {
            orderQuery.setSupplierId(accountId);
            List<OrderEnum.State> canSearchStateList = Arrays.asList(
                    OrderEnum.State.WAIT_DELIVER,
                    OrderEnum.State.WAIT_RECEIVE,
                    OrderEnum.State.DOWN_RECEIVE,
                    OrderEnum.State.SUCCESS,
                    OrderEnum.State.CLOSE
            );
            List<OrderEnum.State> searchOrderStateList = orderQuery.getOrderStateList();
            // 传入有值，且在允许范围内，则覆盖值
            if (CollUtil.isNotEmpty(searchOrderStateList) && canSearchStateList.containsAll(searchOrderStateList)) {
                canSearchStateList = searchOrderStateList;
            }
            orderQuery.setOrderStateList(canSearchStateList);
        } else if (AccountEnum.Identity.MEMBER == identity) {
            orderQuery.setMemberId(accountId);
            // 会员默认只看未删除订单; 显式传值时不覆盖
            if (orderQuery.getShowDelFlag() == null) {
                orderQuery.setShowDelFlag(CommonEnum.YesOrNo.YES);
            }
        }

        return true;
    }

    /**
     * 统计渠道商所有订单状态数量
     *
     * @return 订单状态统计列表
     */
    @GetMapping("/countOrderState")
    public PlatformResult<List<OrderStateCountVO>> countOrderState() {
        // 获取当前渠道商ID
        OrderQuery orderQuery = new OrderQuery();
        if (SecurityUtils.getClient() == AccountEnum.Client.CHANNEL) {
            orderQuery.setChannelId(SecurityUtils.getAccountId());
            orderQuery.setStoreId(SecurityUtils.getAccountId());
        } else if (SecurityUtils.getClient() == AccountEnum.Client.SUPPLIER) {
            orderQuery.setSupplierId(SecurityUtils.getAccountId());
        }
        List<OrderStateCountVO> stateCountList = orderService.countOrderState(orderQuery);
        return PlatformResult.success(stateCountList);
    }

    /**
     * 统计消费者所有订单状态数量
     *
     * @return 订单状态统计列表
     */
    @GetMapping("/countState")
    public PlatformResult<List<OrderStateCountVO>> countState() {
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setMemberId(SecurityUtils.getAccountId());
        // 会员状态统计与列表同口径, 排除会员已删除订单
        orderQuery.setShowDelFlag(CommonEnum.YesOrNo.YES);
        List<OrderStateCountVO> stateCountList = orderService.countOrderState(orderQuery);
        return PlatformResult.success(stateCountList);
    }

    /**
     * 查询物流信息
     *
     * <p>入参 {@code type} (快递公司编码或中文名) 可空, 空时由快递100 按单号自动识别;
     * {@code mobile} 当前未使用</p>
     *
     * <p>出参公司与单号字段与发货单同口径: {@code expressCompanyName} / {@code expressCompanyCode} / {@code expressNo}</p>
     *
     * @param req 物流查询入参
     * @return 物流轨迹
     */
    @PostMapping("/queryLogistics")
    public PlatformResult<LogisticsTrack> queryLogistics(@RequestBody OrderCmd.DeliverQueryReq req) {
        return PlatformResult.success(LogisticsMethod.queryTrack(req.getType(), req.getNumber()));
    }

    /**
     * 查询快递公司列表
     *
     * <p>数据源为快递100 官方编码表 (classpath {@code kuaidi100com.csv}, 1421 家),
     * 进程内存懒加载不落库; 顺序与编码表一致, 国内主流快递在前。
     * 全量条数偏多故分页返回, 前端下拉框可直接搜关键字</p>
     *
     * <p>出参字段 {@code expressCompanyName} / {@code expressCompanyCode} 与发货接口入参同名:
     * 下拉选中后原样回传 {@code deliverCreate} / {@code deliverEdit} 即可, 前端无需字段映射。
     * 发货侧会按本编码表校验公司名, 故发货表单的公司应从本接口取, 不要让用户自由输入</p>
     *
     * @param keyword  名称或编码关键字, 可空, 空则返回全量
     * @param pageNo   页码, 从 1 开始
     * @param pageSize 每页条数
     * @return 快递公司分页
     */
    @GetMapping("/logisticsCompanies")
    public PlatformResult<Page<LogisticsCompany>> getLogisticsCompanies(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNo,
            @RequestParam(defaultValue = "20") long pageSize) {
        List<LogisticsCompany> all = LogisticsMethod.companies(keyword);
        Page<LogisticsCompany> page = new Page<>(pageNo, pageSize, all.size());
        int from = (int) ((pageNo - 1) * pageSize);
        if (from < 0 || from >= all.size()) {
            page.setRecords(Collections.emptyList());
            return PlatformResult.success(page);
        }
        int to = (int) Math.min(from + pageSize, all.size());
        page.setRecords(all.subList(from, to));
        return PlatformResult.success(page);
    }
}
