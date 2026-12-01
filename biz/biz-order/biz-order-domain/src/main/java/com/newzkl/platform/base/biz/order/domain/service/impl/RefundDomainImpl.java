package com.newzkl.platform.base.biz.order.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.newzkl.platform.base.biz.order.domain.adapt.api.*;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.OrderRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundOperationRecordRepository;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.RefundRepository;
import com.newzkl.platform.base.biz.order.domain.service.RefundDomain;
import com.newzkl.platform.base.biz.order.domain.statemachine.RefundStateMachine;
import com.newzkl.platform.base.biz.order.model.dto.RefundDTO;
import com.newzkl.platform.base.biz.order.model.dto.RefundOperationRecordDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuOrderDTO;
import com.newzkl.platform.base.biz.order.model.dto.SkuRefundDTO;
import com.newzkl.platform.base.biz.order.model.dto.cci.CciOrderActivityDTO;
import com.newzkl.platform.base.biz.order.model.req.ApplyPlatformCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundCommand;
import com.newzkl.platform.base.biz.order.model.req.RefundItemCommand;
import com.newzkl.platform.base.biz.order.model.req.query.RefundOperationRecordQuery;
import com.newzkl.platform.base.biz.order.model.req.query.RefundQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SkuOrderQuery;
import com.newzkl.platform.base.biz.order.model.res.RefundAuditRes;
import com.newzkl.platform.base.biz.order.model.res.RefundCreateRes;
import com.newzkl.platform.base.biz.order.model.res.OrderRefundRes;
import com.newzkl.platform.base.biz.order.model.support.api.StoreRPCVO;
import com.newzkl.platform.base.biz.order.model.support.api.SupplierRefundVO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.CciActivityEnum;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.facade.AccountGroupVO;
import com.newzkl.platform.base.common.ddd.model.constant.RefundErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.OrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.Assert;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder.isDev;

/**
* 售后单
* @author KC
*/
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundDomainImpl implements RefundDomain {

    private final RefundRepository refundRepository;
    private final OrderRepository orderRepository;

    private final AccountApi accountApi;
    private final GoodsApi goodsApi;
    private final SupplierApi supplierApi;
    private final LocalMessageApi localMessageApi;
    private final CciActivityApi cciActivityApi;

    @Autowired
    private final DictApi dictApi;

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
     * 判断订单是否被活动配置禁止发起该类型售后
     *
     * <p>按活动订单关联表售后限制项与售后类型映射判断: 仅退款↔NO_REFUND_ONLY、退货退款↔NO_RETURN_REFUND;
     * 换货当前系统无售后类型, NO_EXCHANGE 暂无触发场景; 普通单(非活动单)无关联记录放行,
     * 插件缺席时端口返回空集同普通单放行</p>
     *
     * @param orderRes 订单聚合
     * @param refundType 本次售后类型
     * @return true=活动配置不支持该类型售后
     */
    private boolean cciRefundLimited(OrderRes orderRes, RefundEnum.RefundType refundType) {
        if (refundType == null || orderRes.getId() == null) {
            return false;
        }
        // 活动单 (ext_column2 有值) 才查关联记录, 普通单直接放行, 省一次跨域查询
        if (orderRes.getExtColumn2() == null) {
            return false;
        }
        List<CciOrderActivityDTO> relations = cciActivityApi.listOrderActivity(List.of(orderRes.getId()));
        if (relations.isEmpty() || relations.get(0).getRefundLimitList() == null) {
            return false;
        }
        List<CciActivityEnum.RefundFlag> refundLimitList = relations.get(0).getRefundLimitList();
        return switch (refundType) {
            case MONEY -> refundLimitList.contains(CciActivityEnum.RefundFlag.NO_REFUND_ONLY);
            case MONEY_GOODS -> refundLimitList.contains(CciActivityEnum.RefundFlag.NO_RETURN_REFUND);
        };
    }

    /**
     * 取售后类型名称(拦截文案用)
     *
     * @param refundType 售后类型
     * @return 类型描述, 未知类型回落"该操作"
     */
    private String refundTypeName(RefundEnum.RefundType refundType) {
        return refundType == null ? "该操作" : refundType.getValue();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundCreateRes refundCreate(RefundCommand refundCommand, OrderRes orderRes) {
        RefundCreateRes refundCreateRes = new RefundCreateRes();
        List<String> skuOrderNoList = new ArrayList<>();
        //订单检查
        ThrowsException.isTrue(OrderEnum.State.SUCCESS == orderRes.getOrderState()
            || OrderEnum.State.CLOSE == orderRes.getOrderState(), RefundErrorCode.ORDER_STATE_CANNOT);
        //活动单售后类型拦截: 活动配置限制该售后类型时禁止发起(按订单快照判断, 普通单 list 空放行)
        ThrowsException.isTrue(cciRefundLimited(orderRes, refundCommand.getRefundType()), BaseErrorCode.CUSTOM,
                "该订单参与的活动不支持" + refundTypeName(refundCommand.getRefundType()));
        //会订货平台订单进入派发中及之后的状态不允许申请售后
        OrderSpuInfo mainSpuInfo = orderRes.getMainSpuInfo();
        ThrowsException.isTrue(mainSpuInfo != null && ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO == mainSpuInfo.getPlatformType()
            && orderRes.getOrderState().getCode() >= OrderEnum.State.SENDING.getCode(), RefundErrorCode.OUTER_ORDER_SENDING_CANNOT);
        //SKU订单售后信息查询
        List<SkuRefundDTO> skuRefundResList = orderRepository.skuRefundResList(orderRes.getOrderNo(), null);
        Map<Long, SkuRefundDTO> skuRefundResMap = skuRefundResList.stream().collect(Collectors.toMap(SkuRefundDTO::getSkuId, Function.identity()));
        //SPU维度售后信息查询(按订单与 SPU 聚合)
        List<OrderRefundRes> spuRefundResList = refundRepository.orderRefundResList(orderRes.getOrderNo(), null);
        Map<Long, OrderRefundRes> spuRefundResMap = spuRefundResList.stream().collect(Collectors.toMap(OrderRefundRes::getSpuId, Function.identity()));
        //运费金额
        Money freightAmount = Money.ZERO;
        //本次售后单已计过运费的 SPU (同一 SPU 多行只计一次)
        Set<Long> freightSpuIds = new HashSet<>();
        //各 SPU 运费: 建单时运费只落同 SPU 首个 sku, 同 SPU 累加即该 SPU 运费 (不取 order 头, 避免多 SPU 单整单重复退)
        Map<Long, Money> spuFreightMap = new HashMap<>();
        for (SkuOrderVO skuOrder : orderRes.getSkuOrderList()) {
            if (skuOrder.getSpuId() == null || skuOrder.getAmount() == null
                    || skuOrder.getAmount().getFreightAmount() == null) {
                continue;
            }
            spuFreightMap.merge(skuOrder.getSpuId(), skuOrder.getAmount().getFreightAmount(),
                    (existing, added) -> existing.add(added));
        }
        //商品检查
        for (RefundItemCommand refundItemCommand : refundCommand.getRefundItemCommandList()) {
            SkuRefundDTO skuRefundRes = skuRefundResMap.get(refundItemCommand.getSkuId());
            Integer refundCount;
            ThrowsException.isTrue(skuRefundRes == null, BaseErrorCode.PARAM, "SKU未购买过");
            ThrowsException.isTrue(OrderEnum.State.SUCCESS == skuRefundRes.getSkuOrderState(), BaseErrorCode.PARAM, "已完成的SKU不能售后, SKU_ID:" + skuRefundRes.getSkuId());
            //区分全部售后逻辑和部分售后
            if(refundItemCommand.getCount() == null){
                ThrowsException.isTrue(skuRefundRes.getRefundingCount() > 0, BaseErrorCode.PARAM, "SKU正在售后, SKU_ID:" + refundItemCommand.getSkuId());
                ThrowsException.isTrue(skuRefundRes.getRefundedCount() > 0, BaseErrorCode.PARAM, "SKU已售后, SKU_ID:" + refundItemCommand.getSkuId());
                refundCount = skuRefundRes.getOrderCount();
            }else{
                ThrowsException.isTrue(refundItemCommand.getCount() > skuRefundRes.getOrderCount() - skuRefundRes.getRefundingCount() - skuRefundRes.getRefundedCount(), BaseErrorCode.PARAM, "售后数量超出, SKU_ID:" + refundItemCommand.getSkuId());
                refundCount = refundItemCommand.getCount();
            }
            OrderRefundRes spuRefundRes = spuRefundResMap.get(skuRefundRes.getSpuId());
            // 运费一律退: 同一 SPU 只在首次售后时退整单运费, 防止多次退款重复退运费
            Money itemFreightAmount = resolveFreightRefund(spuRefundRes, freightSpuIds, spuFreightMap);
            if (spuRefundRes != null) {
                int refundingCount = spuRefundRes.getRefundingCount() == null ? 0 : spuRefundRes.getRefundingCount();
                spuRefundRes.setRefundingCount(refundingCount + refundCount);
            }
            freightAmount = freightAmount.add(itemFreightAmount);
            //售后类型检查
            ThrowsException.isTrue(RefundEnum.RefundType.MONEY_GOODS == refundCommand.getRefundType()
                && skuRefundRes.getDeliverCount() == 0, BaseErrorCode.PARAM, "未发货订单不能申请退货退款");
            //添加涉及的sku订单id
            skuOrderNoList.add(skuRefundRes.getSkuOrderNo());
        }
        //初始化售后单 supplierDomain.supplier(edit.getId())
        RefundDTO refund = new RefundDTO();
        refund.init(refundCommand, orderRes, skuRefundResMap, freightAmount);
        refund.setRefundState(getRefundInitState(refundCommand.getIdentity(),
                mainSpuInfo == null ? null : mainSpuInfo.getChannelType()));

        // 补充拓展信息
        RefundExt refundExt = new RefundExt();
        OrderExt orderExt = orderRes.getOrderExt();
        refundExt.setFromOrderState(orderRes.getOrderState());
        if (orderExt != null){
            refundExt.setStoreName(orderExt.getStoreName());
            refundExt.setStoreHead(orderExt.getStoreHead());
        }
        if (StrUtil.isAllBlank(refundExt.getStoreName(),refundExt.getStoreHead())) {
            List<StoreRPCVO> storeList = goodsApi.batchQueryStoreInfo(Collections.singletonList(orderRes.getStoreId()));
            if (CollUtil.isNotEmpty(storeList)) {
                StoreRPCVO store = storeList.get(0);
                refundExt.setStoreName(store.getName());
                refundExt.setStoreHead(store.getLogo());
            }
        }
        SupplierOutVO supplier = supplierApi.getSupplierVO(refund.getSupplierId());
        if (supplier != null) {
            refundExt.setSupplierName(supplier.getName());
        }
        refund.setRefundExt(refundExt);
        refund.setStoreAutoTime(calculateStoreAutoTime());
        //售后单号: 落库时生成, 财务退款流水以此关联 (joinRecordKey)
        refund.setCode(BusinessCodeUtil.generate(BusinessType.ORDER_REFUND_RETURN));
        //持久化售后单
        Long refundId = refundRepository.refundSave(refund);
        refundCreateRes.setRefundId(refundId);
        refundCreateRes.setSkuOrderNoList(skuOrderNoList);
        refundCreateRes.setRefund(refund);

        //修改订单售后中数量, order 级由查询聚合
        for (RefundItemVO refundItem : refund.getItem()) {
            int count = orderRepository.updateSkuRefundingCount(refund.getOrderNo(), refundItem.getSkuId(), refundItem.getCount());
            ThrowsException.isTrue(count != 1, RefundErrorCode.SKU_REFUNDING_COUNT);
        }
        orderRepository.updateOrderRefund(refund.getOrderNo(), CommonEnum.YesOrNo.YES);
        localMessageApi.publishRefundState(refund, null, refund.getRefundState());
        return refundCreateRes;
    }

    /**
     * 计算本次应退运费: 运费一律退, 但同一 SPU 只在首次售后时退一次
     *
     * <p>首次判定取调用前的 refunded/refunding 计数; {@code freightSpuIds} 兼作同单多 SKU 去重,
     * 避免同一 SPU 的多行在同一售后单内重复计运费。运费取值优先用建单金额快照按 SPU 汇总,
     * 无快照的历史单回退 {@code spuRefundRes.freightAmount}。</p>
     *
     * @param spuRefundRes SPU 维度售后统计, 可为 null
     * @param freightSpuIds 本售后单已计过运费的 SPU 集合
     * @param spuFreightMap SPU 维度运费(建单快照汇总)
     * @return 应退运费, 无则 {@link Money#ZERO}
     */
    static Money resolveFreightRefund(OrderRefundRes spuRefundRes, Set<Long> freightSpuIds,
                                      Map<Long, Money> spuFreightMap) {
        if (spuRefundRes == null || spuRefundRes.getSpuId() == null) {
            return Money.ZERO;
        }
        int refundedCount = spuRefundRes.getRefundedCount() == null ? 0 : spuRefundRes.getRefundedCount();
        int refundingCount = spuRefundRes.getRefundingCount() == null ? 0 : spuRefundRes.getRefundingCount();
        if (refundedCount > 0 || refundingCount > 0) {
            return Money.ZERO;
        }
        if (!freightSpuIds.add(spuRefundRes.getSpuId())) {
            return Money.ZERO;
        }
        Money freight = spuFreightMap == null ? null : spuFreightMap.get(spuRefundRes.getSpuId());
        if (freight == null) {
            freight = spuRefundRes.getFreightAmount();
        }
        return freight == null ? Money.ZERO : freight;
    }

    public static RefundEnum.State getRefundInitState(AccountEnum.Identity createRole, SpuEnum.ChannelType spuBelowType) {
        //客户申请
        if(AccountEnum.Identity.MEMBER == createRole){
            return RefundEnum.State.CHANNEL_WAIT;
        }else if(AccountEnum.Identity.CHANNEL == createRole) {
            return RefundEnum.State.SUPPLIER_WAIT;
        }else {
            ThrowsException.exceptionMsg(BaseErrorCode.PARAM, "不支持的下单主体");
        }
        return null;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundAuditRes refuseAudit(Long refundId, AccountEnum.Identity identity, String reason) {
        //查询售后单
        RefundDTO refund = refundRepository.refund(refundId);
        //状态检查
        if(!Arrays.asList(RefundEnum.State.CHANNEL_WAIT,
                RefundEnum.State.SUPPLIER_WAIT).contains(refund.getRefundState())){
            return null;
        }
        RefundDTO refundEdit = new RefundDTO();
        // 拒绝原因落 refund_ext.refuseReason (reason 列是买家申请原因, 且 updateState 不写该列)
        RefundExt refundExt = copyExt(refund.getRefundExt());
        refundExt.setRefuseReason(reason);
        refundEdit.setRefundExt(refundExt);
        refundEdit.setStoreAutoTime(calculateStoreAutoTime());

        // 更新售后单状态
        updateState(refundEdit, refundId, refund.getRefundState(), RefundEnum.State.REFUSE);

        skuOrderEditForRefundClose(refund.getItem());

        return new RefundAuditRes(false, new ArrayList<>(), refund,RefundEnum.State.REFUSE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundAuditRes agreeAuditV2(Long refundId, AccountEnum.Identity identity) {
        log.info("开始执行售后审核通过操作，refundId: {}, role: {}", refundId, identity);
        boolean refundPass = false;
        List<String> skuOrderNoList = new ArrayList<>();
        //查询售后单
        RefundDTO refund = refundRepository.refund(refundId);
        log.info("成功查询到售后单，refund: {}", JSONUtil.toJsonStr(refund));
        //状态检查
        if(!Arrays.asList(RefundEnum.State.CHANNEL_WAIT,
                RefundEnum.State.SUPPLIER_WAIT).contains(refund.getRefundState())){
            return null;
        }
        //状态检查
        RefundEnum.State nextState = null;
        //仅退款
        if(RefundEnum.RefundType.MONEY == refund.getRefundType()){
            log.info("进入【仅退款】流程，refundId: {}", refundId);
            //选品
            if(SpuEnum.ChannelType.SELECTION == refund.getSpuChannelType()){
                //供应商审核
                log.info("商品渠道为【选品】，refundId: {}", refundId);
                nextState = RefundEnum.State.MONEY_ING;
                for (RefundItemVO refundItemVO : refund.getItem()) {
                    skuOrderNoList.add(refundItemVO.getSkuOrderNo());
                }
                refundPass = true;
                log.info("收集到需要更新的SKU订单号列表，数量: {}, refundId: {}", skuOrderNoList.size(), refundId);
                //外部商品
            }else if(SpuEnum.ChannelType.OUT == refund.getSpuChannelType()){

                //供应商审核
                log.info("商品渠道为【外部商品】，refundId: {}", refundId);
                nextState = RefundEnum.State.MONEY_ING;

                for (RefundItemVO refundItemVO : refund.getItem()) {
                    skuOrderNoList.add(refundItemVO.getSkuOrderNo());
                }
                refundPass = true;
            }else {
                log.error("不支持的商品渠道类型，refundId: {}, 渠道类型: {}", refundId, refund.getSpuChannelType());
                ThrowsException.exceptionMsg(BaseErrorCode.PARAM, "不支持的商品渠道类型");
            }
            //退货退款
        } else if(RefundEnum.RefundType.MONEY_GOODS == refund.getRefundType()){
            log.info("进入【退货退款】流程，refundId: {}", refundId);
            //选品
            if(SpuEnum.ChannelType.SELECTION == refund.getSpuChannelType()){
                log.info("商品渠道为【选品】，设置下一步状态为【待提交物流】，refundId: {}", refundId);
                //供应商审核
                if(AccountEnum.Identity.SUPPLIER == identity){
                    nextState = RefundEnum.State.FREIGHT_WAIT;
                //渠道商审核
                }else {
                    nextState = RefundEnum.State.SUPPLIER_WAIT;
                }
                //外部商品
            }else if(SpuEnum.ChannelType.OUT == refund.getSpuChannelType()){
                log.info("商品渠道为【外部商品】，refundId: {}", refundId);
                //渠道商审核
                if(AccountEnum.Identity.CHANNEL == identity){
                    nextState = RefundEnum.State.SUPPLIER_WAIT;
//                    refundRepository.yytRefundCreate(refund);
                }else {
                    nextState = RefundEnum.State.FREIGHT_WAIT;
                }
            }else {
                ThrowsException.exceptionMsg(BaseErrorCode.PARAM, "不支持的商品渠道类型");
            }
        } else {
            ThrowsException.exceptionMsg(BaseErrorCode.PARAM, "不支持的售后类型");
        }
        // 更新售后单状态
        updateState(refund, refundId, refund.getRefundState(), nextState);

        return new RefundAuditRes(refundPass, skuOrderNoList, refund,nextState);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundAuditRes confirmRefundFreight(Long refundId) {
        List<String> skuOrderNoList = new ArrayList<>();
        //查询售后单
        RefundDTO refund = refundRepository.refund(refundId);
        //状态检查
        ThrowsException.isTrue(RefundEnum.State.RECEIVE_WAIT != refund.getRefundState(), BaseErrorCode.PARAM, "当前售后单状态, 无法确认收货");
        // 更新售后单状态
        updateState(refund, refundId, refund.getRefundState(), RefundEnum.State.MONEY_ING);
        for (RefundItemVO refundItemVO : refund.getItem()) {
            skuOrderNoList.add(refundItemVO.getSkuOrderNo());
        }
        RefundAuditRes refundAuditRes = new RefundAuditRes(true, skuOrderNoList, refund,RefundEnum.State.MONEY_ING);

        refundAuditRes.setRefund(refund);
        return refundAuditRes;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitRefundFreight(RefundFreightVO refundFreightVO) {
        //查询售后单
        RefundDTO refund = refundRepository.refund(refundFreightVO.getRefundId());
        //状态检查
        ThrowsException.isTrue(RefundEnum.State.FREIGHT_WAIT != refund.getRefundState(), BaseErrorCode.PARAM, "当前售后单状态,无法提交退货物流");
        //修改数量
        refund.setFreightCompanyName(refundFreightVO.getFreightCompanyName());
        refund.setFreightNo(refundFreightVO.getFreightNo());
        refund.setImages(refundFreightVO.getImages());
        refund.setRefundState(RefundEnum.State.RECEIVE_WAIT);
        RefundExt refundExt = refund.getRefundExt();
        if (Objects.isNull(refundExt)){
            refundExt = new RefundExt();
        }
        refundExt.setFreightCompanyName(refundFreightVO.getFreightCompanyName());
        refundExt.setRemark(refundFreightVO.getRemark());
        refund.setRefundExt(refundExt);
        refund.setStoreAutoTime(calculateStoreAutoTime());

        refundRepository.refundUpdate(refund);
        if(SpuEnum.ChannelType.OUT == refund.getSpuChannelType()){
//            refundRepository.yytSubmitRefundFreight(refund);
        }

        localMessageApi.sendRefundOperationRecord(refund, RefundEnum.State.FREIGHT_WAIT, RefundEnum.State.RECEIVE_WAIT, RefundEnum.RefundOperateTypeEnum.BUYER_RETURN_GOODS);
    }

    private LocalDateTime calculateStoreAutoTime() {
        LocalDateTime dateTime = LocalDateTime.now();
        try {
            if (isDev()) {
                return dateTime.plusMinutes(7L);
            } else {
                Integer autoReceive = orderConfig.get(DictEnum.Key.ORDER_CONFIG).getAutoAgreeRefund();
                return dateTime.plusDays(autoReceive);
            }
        } catch (ExecutionException e) {
            log.error("获取订单配置信息异常,进入默认兜底逻辑", e);
            return dateTime.minusHours(240L);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void refuseRefundFreight(Long refundId) {
        RefundDTO refund = refundRepository.refund(refundId);
        // todo 和 产品 确认 拒绝
        updateState(refundId, RefundEnum.State.RECEIVE_WAIT, RefundEnum.State.REFUSE);
        localMessageApi.sendRefundOperationRecord(refund, refund.getRefundState(), RefundEnum.State.REFUSE, RefundEnum.RefundOperateTypeEnum.SUPPLIER_REFUSE_RECEIPT);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stopAudit(AccountEnum.Identity identity, Long accountId, Long refundId) {
        RefundDTO refund = refundRepository.refund(refundId);
        // 更新售后单状态
        updateState(refund, refund.getId(), refund.getRefundState(), RefundEnum.State.CLOSE);

        skuOrderEditForRefundClose(refund.getItem());

        if(SpuEnum.ChannelType.OUT == refund.getSpuChannelType()){
//            refundRepository.yytRefundCancel(refund);
        }
        RefundEnum.RefundOperateTypeEnum refundOperateTypeEnum = SecurityUtils.getClient() == AccountEnum.Client.CHANNEL
                ? RefundEnum.RefundOperateTypeEnum.CHANNEL_CANCEL_REFUND : RefundEnum.RefundOperateTypeEnum.MEMBER_CANCEL_REFUND;
        localMessageApi.sendRefundOperationRecord(refund, refund.getRefundState(), RefundEnum.State.CLOSE, refundOperateTypeEnum);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyPlatform(ApplyPlatformCommand applyPlatformCommand) {
        RefundDTO refund = refundRepository.refund(applyPlatformCommand.getRefundId());
        ThrowsException.isTrue(Objects.isNull(refund), BaseErrorCode.PARAM, "售后单不存在！");
        RefundExt currentExt = refund.getRefundExt();
        ThrowsException.isTrue(currentExt != null && currentExt.getPlatformResult() != null, BaseErrorCode.CUSTOM, "平台已裁决, 不能再次申请平台介入");
        // 已拒绝时售后中数量已释放, 重新介入须重新占用, 否则介入期间可再开同 SKU 售后造成超退
        if (RefundEnum.State.REFUSE == refund.getRefundState()) {
            occupyRefundingCount(refund);
        }
        RefundDTO refundEdit = new RefundDTO();
        RefundExt refundExt = copyExt(currentExt);
        refundExt.setPlatformApplyReason(applyPlatformCommand.getApplyReason());
        refundEdit.setRefundExt(refundExt);
        updateState(refundEdit, refund.getId(), refund.getRefundState(), RefundEnum.State.PLATFORM_ING);
        localMessageApi.sendRefundOperationRecord(refund, refund.getRefundState(), RefundEnum.State.PLATFORM_ING, RefundEnum.RefundOperateTypeEnum.PLATFORM_WAIT);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundAuditRes platformPass(Long refundId, String reason) {
        RefundDTO refund = requirePlatformIng(refundId);
        RefundDTO refundEdit = new RefundDTO();
        RefundExt refundExt = copyExt(refund.getRefundExt());
        refundExt.setPlatformResult(CommonEnum.YesOrNo.YES);
        refundExt.setPlatformReason(reason);
        refundEdit.setRefundExt(refundExt);
        updateState(refundEdit, refundId, RefundEnum.State.PLATFORM_ING, RefundEnum.State.MONEY_ING);
        refund.setRefundExt(refundExt);
        refund.setRefundState(RefundEnum.State.MONEY_ING);
        localMessageApi.sendRefundOperationRecord(refund, RefundEnum.State.PLATFORM_ING, RefundEnum.State.MONEY_ING, RefundEnum.RefundOperateTypeEnum.PLATFORM_PASS);
        List<String> skuOrderNoList = refund.getItem() == null ? new ArrayList<>()
                : refund.getItem().stream().map(RefundItemVO::getSkuOrderNo).collect(Collectors.toList());
        return new RefundAuditRes(true, skuOrderNoList, refund, RefundEnum.State.MONEY_ING);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void platformReject(Long refundId, String reason) {
        ThrowsException.isTrue(StrUtil.isBlank(reason), BaseErrorCode.PARAM, "平台驳回须填写理由");
        RefundDTO refund = requirePlatformIng(refundId);
        RefundDTO refundEdit = new RefundDTO();
        RefundExt refundExt = copyExt(refund.getRefundExt());
        refundExt.setPlatformResult(CommonEnum.YesOrNo.NO);
        refundExt.setPlatformReason(reason);
        refundExt.setRefuseReason(reason);
        refundEdit.setRefundExt(refundExt);
        updateState(refundEdit, refundId, RefundEnum.State.PLATFORM_ING, RefundEnum.State.REFUSE);
        // 释放售后中数量, 否则自动完成 job (refunding_count=0) 永远捞不到该 SKU
        skuOrderEditForRefundClose(refund.getItem());
        refund.setRefundExt(refundExt);
        localMessageApi.sendRefundOperationRecord(refund, RefundEnum.State.PLATFORM_ING, RefundEnum.State.REFUSE, RefundEnum.RefundOperateTypeEnum.PLATFORM_REJECT);
    }

    /**
     * 校验售后单存在且处于平台介入中
     *
     * @param refundId 售后单ID
     * @return 售后单
     */
    private RefundDTO requirePlatformIng(Long refundId) {
        RefundDTO refund = refundRepository.refund(refundId);
        ThrowsException.isTrue(Objects.isNull(refund), BaseErrorCode.PARAM, "售后单不存在！");
        ThrowsException.isTrue(RefundEnum.State.PLATFORM_ING != refund.getRefundState(), BaseErrorCode.CUSTOM, "当前售后单不在平台介入中, 无法裁决");
        return refund;
    }

    /**
     * 重新占用售后中数量(已拒绝后重新申请平台介入)
     *
     * @param refund 售后单
     */
    private void occupyRefundingCount(RefundDTO refund) {
        if (CollUtil.isEmpty(refund.getItem())) {
            return;
        }
        for (RefundItemVO refundItem : refund.getItem()) {
            int count = orderRepository.updateSkuRefundingCount(refund.getOrderNo(), refundItem.getSkuId(), refundItem.getCount());
            ThrowsException.isTrue(count != 1, RefundErrorCode.SKU_REFUNDING_COUNT);
        }
    }

    /**
     * 复制售后扩展信息
     *
     * <p>状态变更按整列写 refund_ext, 必须在原值上改, 否则店铺名/供应商名等已有字段被清空</p>
     *
     * @param source 原扩展信息, 可为 null
     * @return 新对象
     */
    static RefundExt copyExt(RefundExt source) {
        return source == null ? new RefundExt() : TransferUtils.transfer(source, RefundExt.class);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateState(RefundDTO refundEdit, Long refundId, RefundEnum.State sourceState, RefundEnum.State toState) {
        // 状态机校验: 非法流转在入口即失败, 与仓储层 CAS 构成双重保险
        RefundStateMachine.assertTransit(sourceState, toState);
        // 事件所需的售后单、订单与商品以库中记录为准; 调用方同一事务内已读过该售后单则命中一级缓存, 不额外查库
        RefundDTO refund = refundRepository.refund(refundId);
        int effectRow = refundRepository.updateState(refundEdit, refundId, sourceState, toState);
        if (effectRow <= 0) {
            log.warn("售后状态未变更(已被并发流转或已处于目标态), refundId : {}, {} -> {}", refundId, sourceState, toState);
            ThrowsException.exception(RefundErrorCode.STATE_CONFLICT);
        }
        localMessageApi.publishRefundState(refund, sourceState, toState);
        return effectRow;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateState(Long refundId, RefundEnum.State sourceState, RefundEnum.State toState) {
        // 状态机校验: 非法流转在入口即失败, 与仓储层 CAS 构成双重保险
        RefundStateMachine.assertTransit(sourceState, toState);
        RefundDTO refund = refundRepository.refund(refundId);
        int effectRow = refundRepository.updateState(refundId, sourceState, toState);
        if (effectRow <= 0) {
            log.warn("售后状态未变更(已被并发流转或已处于目标态), refundId : {}, {} -> {}", refundId, sourceState, toState);
            ThrowsException.exception(RefundErrorCode.STATE_CONFLICT);
        }
        localMessageApi.publishRefundState(refund, sourceState, toState);
        return effectRow;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void skuOrderEditForRefundClose(List<RefundItemVO> item) {
        if (CollUtil.isEmpty(item)) {
            return;
        }
        // 只释放本售后单占用的数量: 同 SKU 可能还有其它部分售后在途, 不能整行清零
        for (RefundItemVO refundItem : item) {
            orderRepository.skuOrderEditForRefundClose(refundItem.getSkuOrderNo(), refundItem.getCount());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sellAfterRefundNotify(Long refundId, Long channelId, String outRefundId) {
        RefundDTO refundEdit = new RefundDTO();
        refundEdit.setOutRefundId(outRefundId);
        updateState(refundEdit, refundId, RefundEnum.State.MONEY_ING, RefundEnum.State.SUCCESS);
    }

    @Override
    public RefundRes refundVO(Long refundId) {
        RefundDTO refund = refundRepository.refund(refundId);
        ThrowsException.isTrue(refund == null, BaseErrorCode.CUSTOM, "售后单id错误。当前数据不存在");
        RefundRes refundVO = TransferUtils.transfer(refund, RefundRes.class);
        if (refundVO.getRefundType() == RefundEnum.RefundType.MONEY_GOODS){
            SupplierRefundVO supplierRefundVO = supplierApi.supplierRefundVO(refund.getSupplierId());
            if(supplierRefundVO != null){
                refundVO.setReceiveAddress(supplierRefundVO.getReceiveAddressVO());
            }
        }

        List<Long> storeIds = new ArrayList<>();
        storeIds.add(refundVO.getStoreId());
        List<StoreRPCVO> storeRPCVOS = goodsApi.batchQueryStoreInfo(storeIds);
        if (refundVO.getRefundExt()!=null&& CollUtil.isNotEmpty(storeRPCVOS)){
            StoreRPCVO storeRPCVO = storeRPCVOS.get(0);
            refundVO.getRefundExt().setStoreName(storeRPCVO.getName());
            refundVO.getRefundExt().setStoreHead(storeRPCVO.getLogo());
        }

        List<Long> memberIds = new ArrayList<>();
        memberIds.add(refundVO.getStoreId());
        memberIds.add(refundVO.getMemberId());
        memberIds = memberIds.stream().distinct().collect(Collectors.toList());
        List<AccountGroupVO> accounts = new ArrayList<>();
        if (CollUtil.isNotEmpty(memberIds)){
            accounts.addAll(TransferUtils.transfers(accountApi.listAccountByIds(memberIds), AccountGroupVO.class));
        }
        Map<Long, AccountGroupVO> accountGroupVOMap = accounts.stream().collect(Collectors.toMap(AccountGroupVO::getId, v -> v));
        AccountGroupVO member = accountGroupVOMap.get(refundVO.getMemberId());
        if (Objects.nonNull(member)){
            refundVO.setNickname(member.getNickname());
        }
        return refundVO;
    }

    @Override
    public RefundRes refundVoByOrderNo(String orderNo) {
        RefundDTO refundDTO = refundRepository.refundByOrderNo(orderNo);
        return TransferUtils.transfer(refundDTO, RefundRes.class);
    }

    @Override
    public Page<RefundRes> refundPage(RefundQuery refundQuery) {
        // 售后表无昵称列, 昵称模糊查询先经账号域转成会员ID集合; 查无会员直接空页
        String nickname = StrUtil.trim(refundQuery.getNickname());
        if (StrUtil.isNotBlank(nickname)) {
            List<Long> memberIds = accountApi.queryMember(nickname);
            if (CollUtil.isEmpty(memberIds)) {
                return new Page<>();
            }
            refundQuery.setMemberIdList(memberIds);
        }
        // 默认按创建时间倒序, 前端显式传 sortField 时不覆盖
        refundQuery.initSortField("create_time", true);
        Page<RefundDTO> refundVO = refundRepository.refundPage(refundQuery);

        List<Long> storeIds = refundVO.getRecords().stream().map(RefundDTO::getStoreId).distinct().collect(Collectors.toList());
        List<StoreRPCVO> storeRPCVOS = new ArrayList<>();
        if (CollUtil.isNotEmpty(storeIds)){
            storeRPCVOS.addAll(goodsApi.batchQueryStoreInfo(storeIds));
        }

        List<Long> memberIds = refundVO.getRecords().stream().map(RefundDTO::getMemberId).distinct().collect(Collectors.toList());
        memberIds.addAll(storeIds);
        memberIds = memberIds.stream().distinct().collect(Collectors.toList());
        List<AccountGroupVO> accounts = new ArrayList<>();
        if (CollUtil.isNotEmpty(memberIds)){
            accounts.addAll(accountApi.listAccountByIds(memberIds));
        }
        Page<RefundRes> refundVOPage = TransferUtils.transferPage(refundVO, RefundRes::new);
        if (CollUtil.isNotEmpty(storeRPCVOS)){
            Map<Long, StoreRPCVO> collect = storeRPCVOS.stream().collect(Collectors.toMap(StoreRPCVO::getId, v -> v));
            Map<Long, AccountGroupVO> accountGroupVOMap = accounts.stream().collect(Collectors.toMap(AccountGroupVO::getId, v -> v));
            refundVOPage.getRecords().forEach(v -> {
                RefundExt refundExt  = v.getRefundExt();
                if (refundExt !=null && v.getStoreId() != null ){
                    StoreRPCVO storeRPCVO = collect.get(v.getStoreId());
                    if (Objects.nonNull(storeRPCVO)){
                        refundExt.setStoreName(storeRPCVO.getName());
                        refundExt.setStoreHead(storeRPCVO.getLogo());
                    }
                }
                if (v.getMemberId() != null){
                    AccountGroupVO member = accountGroupVOMap.get(v.getMemberId());
                    if (Objects.nonNull(member)){
                        v.setNickname(member.getNickname());
                    }
                }
                v.setRefundExt(refundExt);
            });
        }
        return refundVOPage;
    }


    private final RefundOperationRecordRepository refundOperationRecordRepository;

    @Override
    public Long createRecord(RefundOperationRecordDTO entity) {
        // 领域规则校验
        Assert.notNull(entity, "售后操作记录不能为空");
        Assert.notNull(entity.getRefundId(), "售后单ID不能为空");
        Assert.notNull(entity.getOperatorRoleCode(), "操作方角色编码不能为空");
        Assert.notNull(entity.getOperatorClient(), "操作方客户端类型不能为空");
        Assert.notNull(entity.getAfterState(), "操作后状态不能为空");
        Assert.hasText(entity.getOperationContent(), "操作内容描述不能为空");
        Assert.isNull(entity.getId(), "新增时ID必须为空");

        // 初始化默认值
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());

        // 调用仓储层保存
        return refundOperationRecordRepository.save(entity);
    }

    @Override
    public List<RefundOperationRecordVO> listRecordByRefundId(Long refundId) {
        Assert.notNull(refundId, "售后单ID不能为空");
        List<RefundOperationRecordDTO> dtoList = refundOperationRecordRepository.listByRefundId(refundId);
        return TransferUtils.transfers(dtoList,RefundOperationRecordVO.class);
    }

    @Override
    public Page<RefundOperationRecordVO> recordPage(RefundOperationRecordQuery query) {
        // 可选参数无需强制校验，空则不参与筛选
        Page<RefundOperationRecordDTO> dtoPage = refundOperationRecordRepository.pageQuery(query);
        return TransferUtils.transferPage(dtoPage, RefundOperationRecordVO.class);
    }
}
