package com.newzkl.platform.base.biz.order.action.task;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.newzkl.platform.base.biz.order.action.config.OrderJobProperties;
import com.newzkl.platform.base.biz.order.application.service.OrderService;
import com.newzkl.platform.base.biz.order.application.service.QueryService;
import com.newzkl.platform.base.biz.order.application.service.RefundService;
import com.newzkl.platform.base.biz.order.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.OrderDomain;
import com.newzkl.platform.base.biz.order.domain.service.RefundDomain;
import com.newzkl.platform.base.biz.order.model.dto.OrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.req.query.OrderQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.biz.order.model.vo.RefundExt;
import com.newzkl.platform.base.biz.order.model.vo.SkuOrderVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder.isDev;

/**
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderTaskJobHandler {

    private final OrderDomain orderDomain;
    private final OrderService orderService;
    private final QueryService queryService;
    private final DictApi dictApi;
    private final LocalMessageApi localMessageApi;
    private final RefundRepository refundRepository;
    private final RefundService refundService;
    private final RefundDomain refundDomain;
    private final OrderRepository orderRepository;
    private final OrderJobProperties orderJobProperties;

    private static final String SUCCESS = "SUCCESS";

    /**
     * 订单自动流转配置缺省天数(字典未配置时兜底)
     */
    static final int DEFAULT_ORDER_CONFIG_DAYS = 7;

    /**
     * 订单自动流转配置项
     */
    enum OrderConfigItem {
        /** 发货后自动收货 */
        AUTO_RECEIVE,
        /** 收货后自动完成 */
        AUTO_COMPLETE,
        /** 售后申请后自动同意 */
        AUTO_AGREE_REFUND,
        /** 售后待填物流/已拒绝后超时自动关闭 */
        AUTO_CLOSE_REFUND
    }

    /**
     * 解析订单自动流转天数
     *
     * <p>各 job 取各自独立配置项, 新项缺省回退旧 {@code notRefund}, 再缺省 {@link #DEFAULT_ORDER_CONFIG_DAYS};
     * 自动收货无旧口径, 直接缺省。2026-10-20 签字: 拆 4 个独立配置, 不再互相借用语义不符的配置项</p>
     *
     * @param config 订单配置, 可为 null
     * @param item   配置项
     * @return 天数
     */
    static int resolveConfigDays(OrderConfigVO config, OrderConfigItem item) {
        if (config == null) {
            return DEFAULT_ORDER_CONFIG_DAYS;
        }
        Integer value = switch (item) {
            case AUTO_RECEIVE -> config.getAutoReceive();
            case AUTO_COMPLETE -> config.getAutoComplete();
            case AUTO_AGREE_REFUND -> config.getAutoAgreeRefund();
            case AUTO_CLOSE_REFUND -> config.getAutoCloseRefund();
        };
        if (value != null) {
            return value;
        }
        if (item != OrderConfigItem.AUTO_RECEIVE && config.getNotRefund() != null) {
            return config.getNotRefund();
        }
        return DEFAULT_ORDER_CONFIG_DAYS;
    }

    /**
     * 读取订单配置, 字典缺失或加载异常返回 null 交 {@link #resolveConfigDays} 兜底
     *
     * @return 订单配置, 读取失败返回 null
     */
    private OrderConfigVO loadOrderConfigQuietly() {
        try {
            return orderConfig.get(DictEnum.Key.ORDER_CONFIG);
        } catch (Exception e) {
            log.warn("订单配置读取失败, 自动流转任务使用缺省天数", e);
            return null;
        }
    }

    /**
     * 计算 job 截止时间: dev 环境固定 7 分钟, 其余按配置天数
     *
     * @param item 配置项
     * @return 截止时间
     */
    private LocalDateTime offsetByConfig(OrderConfigItem item) {
        Date date = new Date();
        DateTime offsetDate;
        if (isDev()) {
            offsetDate = DateUtil.offset(date, DateField.MINUTE, -7);
        } else {
            offsetDate = DateUtil.offset(date, DateField.HOUR, -24 * resolveConfigDays(loadOrderConfigQuietly(), item));
        }
        return DateUtil.toLocalDateTime(offsetDate);
    }

    /**
     * 按交易单号归组
     *
     * @param skuOrderList SKU 订单列表
     * @return 交易单号 → 该单 SKU 列表 (可变, 供后续合并)
     */
    private Map<String, List<SkuOrderVO>> groupByOrderNo(List<SkuOrderVO> skuOrderList) {
        Map<String, List<SkuOrderVO>> map = new LinkedHashMap<>();
        if (CollUtil.isEmpty(skuOrderList)) {
            return map;
        }
        for (SkuOrderVO skuOrder : skuOrderList) {
            if (skuOrder == null || StrUtil.isBlank(skuOrder.getOrderNo())) {
                continue;
            }
            map.computeIfAbsent(skuOrder.getOrderNo(), k -> new ArrayList<>()).add(skuOrder);
        }
        return map;
    }

    /**
     * 把「测试物流前缀」订单并入待推进分组
     *
     * <p>仅供非 prod 环境加速流转: prod profile 直接跳过, 前缀留空亦跳过, 故生产零生效、
     * 零附加查询。同一订单若已因超时入组, 只补齐其尚未入组的 SKU, 避免重复推进。</p>
     *
     * @param groups 已按交易单号归组的待推进结果 (原地追加)
     * @param state  SKU 订单状态
     */
    private void mergeTestExpressOrders(Map<String, List<SkuOrderVO>> groups, OrderEnum.State state) {
        String prefix = orderJobProperties.getTestExpressPrefix();
        if (SecurityContextHolder.isProd() || StrUtil.isBlank(prefix)) {
            return;
        }
        List<String> orderNoList = orderRepository.deliverOrderNoListByExpressPrefix(prefix.trim());
        if (CollUtil.isEmpty(orderNoList)) {
            return;
        }
        SkuOrderQuery query = new SkuOrderQuery();
        query.setOrderState(state);
        query.setRefundingCount(0);
        query.setOrderNoList(orderNoList);
        Map<String, List<SkuOrderVO>> prefixGroups = groupByOrderNo(queryService.skuOrderVOList(query).getRecords());
        for (Map.Entry<String, List<SkuOrderVO>> entry : prefixGroups.entrySet()) {
            List<SkuOrderVO> exist = groups.get(entry.getKey());
            if (exist == null) {
                groups.put(entry.getKey(), entry.getValue());
                continue;
            }
            Set<String> existNos = exist.stream().map(SkuOrderVO::getSkuOrderNo).collect(Collectors.toSet());
            entry.getValue().stream()
                    .filter(sku -> !existNos.contains(sku.getSkuOrderNo()))
                    .forEach(exist::add);
        }
        log.info("测试物流前缀直通: prefix={}, 命中订单数={}", prefix, orderNoList.size());
    }

    LoadingCache<DictEnum.Key, OrderConfigVO> orderConfig = CacheBuilder.newBuilder()
            .maximumSize(20)
            .expireAfterWrite(1, TimeUnit.DAYS)
            .build(new CacheLoader<>() {
                @Nullable
                @Override
                public OrderConfigVO load(@Nullable DictEnum.Key key) {
                    return dictApi.get(key.getCode());
                }
            });

    /**
     * 派发订单
     */
    //@Scheduled(cron = "0 0/1 * * * ? ")
    @XxlJob("orderSend")
    public ReturnT<String> orderSend(String param)  {
        Date date = new Date();
        DateTime offsetDate = null;
        if(isDev()){
            offsetDate = DateUtil.offset(date, DateField.MINUTE, -1);
        }else {
            offsetDate = DateUtil.offset(date, DateField.MINUTE, -15);
        }
        LocalDateTime offsetLocalDate = DateUtil.toLocalDateTime(offsetDate);
        //取出创建时间早于 now-15分钟(dev 1 分钟)且处于派发中的订单, 转待发货
        OrderQuery orderQuery = new OrderQuery();
        orderQuery.setOrderState(OrderEnum.State.SENDING);
        orderQuery.setCreateEndTime(offsetLocalDate);
        List<String> orderNoList = queryService.orderNoList(orderQuery);

        orderDomain.sendOrder(orderNoList);
        log.info("自动派发订单");
        return new ReturnT<>(SUCCESS);
    }
    /**
     * 自动收货
     */
    //@Scheduled(cron = "0 0/1 * * * ? ")
    @XxlJob("orderReceive")
    public ReturnT<String> orderReceive(String param) {
        LocalDateTime offsetLocalDate = offsetByConfig(OrderConfigItem.AUTO_RECEIVE);
        //待收货,超过发货时间*天,无售后
        SkuOrderQuery orderQuery = new SkuOrderQuery();
        orderQuery.setOrderState(OrderEnum.State.WAIT_RECEIVE);
        orderQuery.setLessDeliverTime(offsetLocalDate);
        orderQuery.setRefundingCount(0);
        List<SkuOrderVO> skuOrderVOList = queryService.skuOrderVOList(orderQuery).getRecords();
        Map<String, List<SkuOrderVO>> skuOrderVOMap = groupByOrderNo(skuOrderVOList);
        // 测试直通: 带测试物流前缀的订单跳过超时等待, 直接收货
        mergeTestExpressOrders(skuOrderVOMap, OrderEnum.State.WAIT_RECEIVE);
        for (Map.Entry<String, List<SkuOrderVO>> entry : skuOrderVOMap.entrySet()) {
            List<String> skuOrderNoList = entry.getValue().stream().map(SkuOrderVO::getSkuOrderNo).collect(Collectors.toList());
            if(ObjectUtil.isNotEmpty(skuOrderNoList)){
                // 单条失败只记日志, 不中断整批(避免脏单每轮重抛卡死其余超时收货)
                try {
                    orderService.receiveSkuOrder(entry.getKey(), skuOrderNoList);
                } catch (Exception e) {
                    log.error("自动收货失败, orderNo={}", entry.getKey(), e);
                }
            }
        }
        log.info("自动收货订单");
        return new ReturnT<>(SUCCESS);
    }
    /**
     * 物流签收扫描
     *
     * <p>扫未标记签收的发货单查快递轨迹, 已签收的投递签收事件(上链存证订阅)并回写标记;
     * 单条失败不中断整批, 未签收包裹下轮重查(轨迹查询带缓存)</p>
     */
    @XxlJob("orderSignedScan")
    public ReturnT<String> orderSignedScan(String param) {
        int signedCount = orderDomain.scanLogisticsSigned();
        log.info("物流签收扫描任务执行完成, 投递签收事件 {} 条", signedCount);
        return new ReturnT<>(SUCCESS);
    }
    /**
     * 自动完成
     */
    //@Scheduled(cron = "0 0/1 * * * ? ")
    @XxlJob("orderComplete")
    public ReturnT<String> orderComplete(String param) {
        LocalDateTime offsetLocalDate = offsetByConfig(OrderConfigItem.AUTO_COMPLETE);
        //已收货, 超过发货时间*天, 无售后
        SkuOrderQuery orderQuery = new SkuOrderQuery();
        orderQuery.setOrderState(OrderEnum.State.DOWN_RECEIVE);
        orderQuery.setLessReceiveTime(offsetLocalDate);
        orderQuery.setRefundingCount(0);
        List<SkuOrderVO> skuOrderVOList = queryService.skuOrderVOList(orderQuery).getRecords();
        Map<String, List<SkuOrderVO>> skuOrderVOMap = groupByOrderNo(skuOrderVOList);
        // 测试直通: 带测试物流前缀的订单跳过超时等待, 直接完成
        mergeTestExpressOrders(skuOrderVOMap, OrderEnum.State.DOWN_RECEIVE);
        for (Map.Entry<String, List<SkuOrderVO>> entry : skuOrderVOMap.entrySet()) {
            List<String> skuOrderNoList = entry.getValue().stream().map(SkuOrderVO::getSkuOrderNo).collect(Collectors.toList());
            if(ObjectUtil.isNotEmpty(skuOrderNoList)){
                // 单条失败只记日志, 不中断整批(避免脏单每轮重抛卡死其余超时完成)
                try {
                    orderService.completeSkuOrder(entry.getKey(), skuOrderNoList);
                } catch (Exception e) {
                    log.error("自动完成失败, orderNo={}", entry.getKey(), e);
                }
            }
        }
        log.info("自动完成订单");
        return new ReturnT<>(SUCCESS);
    }

    /**
     * 渠道商待付款 超时自动关闭
     * @param param
     * @return
     */
    @XxlJob("channelCancelOrder")
    public ReturnT<String> channelCancelOrder(String param){
        LocalDateTime oneDayAgo;
        if(isDev()){//测试环境7分钟
            oneDayAgo = LocalDateTime.now().minusMinutes(7);
        }else {//生产环境5天
            oneDayAgo = LocalDateTime.now().minusDays(5);
        }
        List<OrderDTO> orders = orderDomain.listDOByOrderStateAndUpdateTimeLessThan(OrderEnum.State.CHANNEL_WAIT_PAY, oneDayAgo);
        if (CollUtil.isEmpty(orders)){
            log.info("渠道商没有待付款且超时的订单");
            return new ReturnT<>(SUCCESS);
        }
        for (OrderDTO order : orders) {
            orderDomain.channelCancelOrder(order.getOrderNo(),"渠道商采购金不足，超时未支付订单关闭！");
        }
        return new ReturnT<>(SUCCESS);
    }
    // ----------------------------------------------售后单任务--------------------------------------------------
    /**
     * 售后同意
     */
    //@Scheduled(cron = "0 0/1 * * * ? ")
    @XxlJob("refundAgree")
    public ReturnT<String> refundAgree(String param) {
        LocalDateTime offsetLocalDate = offsetByConfig(OrderConfigItem.AUTO_AGREE_REFUND);
        //待审核/待确认收货, 状态停留超过 N 天
        RefundQuery refundQuery = new RefundQuery();
        refundQuery.setRefundStateList(Arrays.asList(
                RefundEnum.State.CHANNEL_WAIT,
                RefundEnum.State.SUPPLIER_WAIT,
                RefundEnum.State.RECEIVE_WAIT));
        refundQuery.setStateTimeLess(offsetLocalDate);
        List<RefundDTO> refundVOList = refundRepository.page(refundQuery).getRecords();
        for (RefundDTO refundVO : refundVOList) {
            // 单条失败只记日志, 不中断整批(避免一张脏单卡死所有超时售后)
            try {
                autoAgreeRefund(refundVO);
            } catch (Exception e) {
                log.error("售后超时自动同意失败, refundId={}", refundVO.getId(), e);
            }
        }
        log.info("自动售后同意");
        return new ReturnT<>(SUCCESS);
    }

    /**
     * 售后单 待提交物流 已拒绝 超时自动关闭
     * @param param
     * @return
     */
    @XxlJob("refundOrderClose")
    public ReturnT<String> refundOrderClose(String param) {
        LocalDateTime offsetLocalDate = offsetByConfig(OrderConfigItem.AUTO_CLOSE_REFUND);
        //待提交物流 和 已拒绝 但未关闭的订单
        RefundQuery refundQuery = new RefundQuery();
        refundQuery.setRefundStateList(Arrays.asList(RefundEnum.State.REFUSE,RefundEnum.State.FREIGHT_WAIT));
        refundQuery.setStateTimeLess(offsetLocalDate);
        List<RefundDTO> refundVOList = refundRepository.page(refundQuery).getRecords();
        for (RefundDTO refundVO : refundVOList) {
            RefundDTO refundEdit = new RefundDTO();
            // 在原扩展信息上改: refund_ext 整列写, 新建对象会清空店铺名/供应商名等
            RefundExt refundExt = refundVO.getRefundExt() == null ? new RefundExt()
                    : TransferUtils.transfer(refundVO.getRefundExt(), RefundExt.class);
            refundExt.setCloseReason("超时系统自动关闭");
            refundEdit.setRefundExt(refundExt);
            // 状态变更与退款状态事件统一走领域方法
            try {
                refundDomain.updateState(refundEdit, refundVO.getId(), refundVO.getRefundState(), RefundEnum.State.CLOSE);
                refundDomain.skuOrderEditForRefundClose(refundVO.getItem());
                localMessageApi.sendRefundOperationRecord(refundVO, refundVO.getRefundState(), RefundEnum.State.CLOSE, RefundEnum.RefundOperateTypeEnum.BUYER_TIMEOUT_CLOSE);
                log.info("当前售后单（商家拒绝）超时自动关闭：{}",refundVO.getId());
            }catch (Exception e) {
                log.error("售后超时自动关闭失败, refundId={}", refundVO.getId(), e);
            }
        }

        return new ReturnT<>(SUCCESS);
    }

    /**
     * 售后退款结果查询
     *
     * <p>汇付退款受理为处理中时售后单停在退款中, 本 job 查询实际退款结果: 成功才推进售后完成
     * (打款通知/结算联动/订单收敛), 处理中或失败保持原状等下一轮/人工核对</p>
     *
     * @param param job 参数 (未使用)
     * @return 执行结果
     */
    //@Scheduled(cron = "0 0/1 * * * ? ")
    @XxlJob("refundQuery")
    public ReturnT<String> refundQuery(String param) {
        RefundQuery refundQuery = new RefundQuery();
        refundQuery.setRefundStateList(List.of(RefundEnum.State.MONEY_ING));
        List<RefundDTO> refundList = refundRepository.page(refundQuery).getRecords();
        for (RefundDTO refund : refundList) {
            // 单条失败只记日志, 不中断整批(避免一张脏单卡死所有退款查询)
            try {
                refundService.refundQuery(refund.getId());
            } catch (Exception e) {
                log.error("售后退款结果查询失败, refundId={}", refund.getId(), e);
            }
        }
        log.info("售后退款结果查询完成, 退款中单数:{}", refundList.size());
        return new ReturnT<>(SUCCESS);
    }

    /**
     * 单张售后超时自动同意
     *
     * <p>待渠道商/供应商审核 → 按对应身份自动审核通过; 待确认收货 → 走供应商确认收货全链
     * (退款打款 + 结算联动 + 订单收敛), 不能只改到退款中, 否则售后单永久卡在 MONEY_ING</p>
     *
     * @param refund 超时售后单
     */
    void autoAgreeRefund(RefundDTO refund) {
        if (RefundEnum.State.CHANNEL_WAIT == refund.getRefundState()) {
            refundService.audit(AccountEnum.Identity.CHANNEL, refund.getId(), null, CommonEnum.YesOrNo.YES, "系统自动审核", true);
        } else if (RefundEnum.State.SUPPLIER_WAIT == refund.getRefundState()) {
            refundService.audit(AccountEnum.Identity.SUPPLIER, refund.getId(), null, CommonEnum.YesOrNo.YES, null, true);
        } else if (RefundEnum.State.RECEIVE_WAIT == refund.getRefundState()) {
            refundService.supplierConfirmRefundFreight(refund.getId());
        }
    }
}
