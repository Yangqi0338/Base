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
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.SupplierOutVO;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.OrderErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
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
* @author fang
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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundCreateRes refundCreate(RefundCommand refundCommand, OrderRes orderRes) {
        RefundCreateRes refundCreateRes = new RefundCreateRes();
        List<String> skuOrderNoList = new ArrayList<>();
        //订单检查
        if(OrderEnum.State.SUCCESS == orderRes.getOrderState()
            || OrderEnum.State.CLOSE == orderRes.getOrderState()){
            ThrowsException.exception(RefundErrorCode.ORDER_STATE_CANNOT);
        }
        //会订货平台订单进入派发中及之后的状态不允许申请售后
        OrderSpuInfo mainSpuInfo = orderRes.getMainSpuInfo();
        if(mainSpuInfo != null && ThirdPartyOrderEnum.PlatformTypeEnum.HUI_DING_HUO == mainSpuInfo.getPlatformType()
            && orderRes.getOrderState().getCode() >= OrderEnum.State.SENDING.getCode()){
            ThrowsException.exception(RefundErrorCode.OUTER_ORDER_SENDING_CANNOT);
        }
        //SKU订单售后信息查询
        List<SkuRefundDTO> skuRefundResList = orderRepository.skuRefundResList(orderRes.getOrderNo(), null);
        Map<Long, SkuRefundDTO> skuRefundResMap = skuRefundResList.stream().collect(Collectors.toMap(SkuRefundDTO::getSkuId, Function.identity()));
        //SPU维度售后信息查询(SpuOrder 层折叠后按 order + spu 聚合)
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
            if(skuRefundRes == null){
                ThrowsException.exception(BaseErrorCode.PARAM, "SKU未购买过");
            }
            if(OrderEnum.State.SUCCESS == skuRefundRes.getSkuOrderState()){
                ThrowsException.exception(BaseErrorCode.PARAM, "已完成的SKU不能售后, SKU_ID:" + skuRefundRes.getSkuId());
            }
            //区分全部售后逻辑和部分售后
            if(refundItemCommand.getCount() == null){
                if(skuRefundRes.getRefundingCount() > 0) {
                    ThrowsException.exception(BaseErrorCode.PARAM, "SKU正在售后, SKU_ID:" + refundItemCommand.getSkuId());
                }
                if(skuRefundRes.getRefundedCount() > 0){
                    ThrowsException.exception(BaseErrorCode.PARAM, "SKU已售后, SKU_ID:" + refundItemCommand.getSkuId());
                }
                refundCount = skuRefundRes.getOrderCount();
            }else{
                if(refundItemCommand.getCount() > skuRefundRes.getOrderCount() - skuRefundRes.getRefundingCount() - skuRefundRes.getRefundedCount()){
                    ThrowsException.exception(BaseErrorCode.PARAM, "售后数量超出, SKU_ID:" + refundItemCommand.getSkuId());
                }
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
            if(RefundEnum.RefundType.MONEY_GOODS == refundCommand.getRefundType()
                && skuRefundRes.getDeliverCount() == 0){
                ThrowsException.exception(BaseErrorCode.PARAM, "未发货订单不能申请退货退款");
            }
            //添加涉及的sku订单id
            skuOrderNoList.add(skuRefundRes.getSkuOrderNo());
        }
        //初始化售后单 supplierDomain.supplier(edit.getId())
        RefundDTO refund = new RefundDTO();
        refund.init(refundCommand, orderRes, skuRefundResMap, freightAmount);
        refund.setRefundState(getRefundInitState(refundCommand.getIdentity(),
                mainSpuInfo == null ? null : mainSpuInfo.getChannelType()));
        refund.setFromOrderState(orderRes.getOrderState());

        // 补充拓展信息
        RefundExt refundExt = new RefundExt();
        OrderExt orderExt = orderRes.getOrderExt();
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

        //修改订单售后中数量 (SpuOrder 层折叠: 原 spu_order.refund_quantity 冗余列已删, 只落 sku 级, order 级由查询聚合)
        for (RefundItemVO refundItem : refund.getItem()) {
            int count = orderRepository.updateSkuRefundingCount(refund.getOrderNo(), refundItem.getSkuId(), refundItem.getCount());
            if (count != 1){
                ThrowsException.exception(RefundErrorCode.SKU_REFUNDING_COUNT);
            }
        }
        //进行中售后单 +1: 售后单已落库, 供 BI 按供应商统计「售后单数量」
        localMessageApi.publishRefundApply(refundId, refund.getOrderId(), refund.getSupplierId(),
                LocalDateTime.now());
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
            ThrowsException.exception(BaseErrorCode.PARAM);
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
        refundEdit.setReason(reason);
        refundEdit.setStoreAutoTime(calculateStoreAutoTime());

        // 更新售后单状态
        updateState(refundEdit, refundId, refund.getRefundState(), RefundEnum.State.REFUSE);

        skuOrderEditForRefundClose(refund.getItem());

        //进入终态(已拒绝) → 进行中售后单 -1
        publishRefundFinish(refund, RefundEnum.State.REFUSE);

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
                ThrowsException.exception(BaseErrorCode.PARAM);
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
                ThrowsException.exception(BaseErrorCode.PARAM);
            }
        } else {
            ThrowsException.exception(BaseErrorCode.PARAM);
        }
        // 更新售后单状态
        updateState(refund, refundId, refund.getRefundState(), nextState);

        if(refundPass){
            // SKU/主单状态由 OrderDomain#orderRefundUpdateState 统一处理(改 sku + 收敛 + 投状态事件)
            // 供货商品销售减项(BI): 退款通过 → 该供应商该商品销量/销售额 -
            localMessageApi.publishSupplyGoodsSoldRefund(refund, LocalDateTime.now());
        }
        return new RefundAuditRes(refundPass, skuOrderNoList, refund,nextState);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundAuditRes confirmRefundFreight(Long refundId) {
        List<String> skuOrderNoList = new ArrayList<>();
        //查询售后单
        RefundDTO refund = refundRepository.refund(refundId);
        //状态检查
        if(RefundEnum.State.RECEIVE_WAIT != refund.getRefundState()){
            ThrowsException.exception(BaseErrorCode.PARAM, "当前售后单状态, 无法确认收货");
        }
        // 更新售后单状态
        updateState(refund, refundId, refund.getRefundState(), RefundEnum.State.MONEY_ING);
        for (RefundItemVO refundItemVO : refund.getItem()) {
            skuOrderNoList.add(refundItemVO.getSkuOrderNo());
        }
        RefundAuditRes refundAuditRes = new RefundAuditRes(true, skuOrderNoList, refund,RefundEnum.State.MONEY_ING);

        // SKU/主单状态由 OrderDomain#orderRefundUpdateState 统一处理(改 sku + 收敛 + 投状态事件)
        // 供货商品销售减项(BI): 确认收货即售后成立 → 该供应商该商品销量/销售额 -
        localMessageApi.publishSupplyGoodsSoldRefund(refund, LocalDateTime.now());

        refundAuditRes.setRefund(refund);
        return refundAuditRes;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitRefundFreight(RefundFreightVO refundFreightVO) {
        //查询售后单
        RefundDTO refund = refundRepository.refund(refundFreightVO.getRefundId());
        //状态检查
        if(RefundEnum.State.FREIGHT_WAIT != refund.getRefundState()){
            ThrowsException.exception(BaseErrorCode.PARAM, "当前售后单状态,无法提交退货物流");
        }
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
        int effectRow = updateState(refundId, RefundEnum.State.RECEIVE_WAIT, RefundEnum.State.REFUSE);
        localMessageApi.sendRefundOperationRecord(refund, refund.getRefundState(), RefundEnum.State.REFUSE, RefundEnum.RefundOperateTypeEnum.SUPPLIER_REFUSE_RECEIPT);
        //进入终态(已拒绝) → 进行中售后单 -1; 仅状态真的流转才发, 重复调用不重复扣减
        if (effectRow > 0) {
            publishRefundFinish(refund, RefundEnum.State.REFUSE);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stopAudit(AccountEnum.Identity identity, Long accountId, Long refundId) {
        RefundDTO refund = refundRepository.refund(refundId);
        // 更新售后单状态
        int effectRow = updateState(refund, refund.getId(), refund.getRefundState(), RefundEnum.State.CLOSE);

        skuOrderEditForRefundClose(refund.getItem());

        if(SpuEnum.ChannelType.OUT == refund.getSpuChannelType()){
//            refundRepository.yytRefundCancel(refund);
        }
        RefundEnum.RefundOperateTypeEnum refundOperateTypeEnum = SecurityUtils.getClient() == AccountEnum.Client.CHANNEL
                ? RefundEnum.RefundOperateTypeEnum.CHANNEL_CANCEL_REFUND : RefundEnum.RefundOperateTypeEnum.MEMBER_CANCEL_REFUND;
        localMessageApi.sendRefundOperationRecord(refund, refund.getRefundState(), RefundEnum.State.CLOSE, refundOperateTypeEnum);
        //进入终态(已关闭) → 进行中售后单 -1; 仅状态真的流转才发, 重复调用不重复扣减
        if (effectRow > 0) {
            publishRefundFinish(refund, RefundEnum.State.CLOSE);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void applyPlatform(ApplyPlatformCommand applyPlatformCommand) {
        RefundDTO refund = refundRepository.refund(applyPlatformCommand.getRefundId());
        if (Objects.isNull(refund)) {
            ThrowsException.exception(BaseErrorCode.PARAM, "售后单不存在！");
        }
        updateState(applyPlatformCommand.getRefundId(), refund.getRefundState(), RefundEnum.State.PLATFORM_ING);
        localMessageApi.sendRefundOperationRecord(refund, refund.getRefundState(), RefundEnum.State.PLATFORM_ING, RefundEnum.RefundOperateTypeEnum.PLATFORM_WAIT);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void platformExecute(Long refundId, Integer execute) {
        RefundDTO refund = refundRepository.refund(refundId);
        if (Objects.isNull(refund)) {
            ThrowsException.exception(BaseErrorCode.PARAM, "售后单不存在！");
        }
        // 平台介入裁决: 0 渠道商原因(驳回) 1 供应商原因(通过)
        // TODO[platform-execute] 裁决后状态流转与退款/驳回扣款编排待定, 当前仅落操作记录
        RefundEnum.State toState = execute != null && execute == 1 ? RefundEnum.State.MONEY_ING : RefundEnum.State.REFUSE;
        int effectRow = updateState(refundId, refund.getRefundState(), toState);
        localMessageApi.sendRefundOperationRecord(refund, refund.getRefundState(), toState, RefundEnum.RefundOperateTypeEnum.PLATFORM_ING);
        //平台介入驳回(已拒绝)属终态 → 进行中售后单 -1; 通过则转入退款中(中间态), 不减
        if (effectRow > 0 && RefundEnum.State.REFUSE == toState) {
            publishRefundFinish(refund, toState);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateState(RefundDTO refundEdit, Long refundId, RefundEnum.State sourceState, RefundEnum.State toState) {
        // 状态机校验: 非法流转在入口即失败, 与仓储层 CAS 构成双重保险
        RefundStateMachine.assertTransit(sourceState, toState);
        // 事件所需的订单类型/下单主体以库中记录为准; 调用方同事务内已读过该售后单则命中一级缓存, 不额外查库
        RefundDTO refund = refundRepository.refund(refundId);
        int effectRow = refundRepository.updateState(refundEdit, refundId, sourceState, toState);
        if (effectRow <= 0) {
            log.warn("售后状态未变更(已被并发流转或已处于目标态), refundId : {}, {} -> {}", refundId, sourceState, toState);
            throw new PlatformException(OrderErrorCode.STATE_ERROR);
        }
        localMessageApi.publishRefundState(refund.getOrderType(), refund.getChannelId(), refundId, sourceState, toState);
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
            throw new PlatformException(OrderErrorCode.STATE_ERROR);
        }
        localMessageApi.publishRefundState(refund.getOrderType(), refund.getChannelId(), refundId, sourceState, toState);
        return effectRow;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void skuOrderEditForRefundClose(List<RefundItemVO> item) {
        List<String> skuOrderNoList = item.stream().map(RefundItemVO::getSkuOrderNo).toList();
        orderRepository.skuOrderEditForRefundClose(skuOrderNoList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sellAfterRefundNotify(Long refundId, Long channelId, String outRefundId) {
        RefundDTO refund = refundRepository.refund(refundId);
        RefundDTO refundEdit = new RefundDTO();
        refundEdit.setOutRefundId(outRefundId);
        int effectRow = updateState(refundEdit, refundId, RefundEnum.State.MONEY_ING, RefundEnum.State.SUCCESS);
        //进入终态(已完成) → 进行中售后单 -1; 仅状态真的流转才发, 重复回调不重复扣减
        if (effectRow > 0) {
            publishRefundFinish(refund, RefundEnum.State.SUCCESS);
        }
    }

    /**
     * 售后进入终态(已完成/已拒绝/已关闭) → 投"售后结束"事件: BI 侧该供应商「进行中售后单」-1
     *
     * <p>只在终态调用, 中间态(待审核/待退货/退款中)不得调用, 否则口径会提前扣减</p>
     */
    private void publishRefundFinish(RefundDTO refund, RefundEnum.State state) {
        localMessageApi.publishRefundFinish(refund.getId(), refund.getOrderId(), refund.getSupplierId(),
                state.getCode(), LocalDateTime.now());
    }

    @Override
    public RefundRes refundVO(Long refundId) {
        RefundDTO refund = refundRepository.refund(refundId);
        if (refund == null){
            ThrowsException.exception(BaseErrorCode.CUSTOM,"售后单id错误。当前数据不存在");
        }
        RefundRes refundVO = TransferUtils.transfer(refund, RefundRes.class);
        populateRefundExt(refundVO, refund);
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
        RefundRes refundVO = TransferUtils.transfer(refundDTO, RefundRes.class);
        populateRefundExt(refundVO, refundDTO);
        return refundVO;
    }

    @Override
    public Page<RefundRes> refundPage(RefundQuery refundQuery) {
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
        Page<RefundRes> refundVOPage = TransferUtils.transferPage(refundVO, RefundRes.class);
        for (int i = 0; i < refundVOPage.getRecords().size(); i++) {
            populateRefundExt(refundVOPage.getRecords().get(i), refundVO.getRecords().get(i));
        }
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

    private void populateRefundExt(RefundRes refundVO, RefundDTO refund) {
        RefundExt refundExt = refundVO.getRefundExt();
        if (refundExt == null) {
            refundExt = new RefundExt();
        }
        refundExt.setOutRefundAddress(refund.getOutRefundAddress());
        refundExt.setRefuseReason(refund.getRefuseReason());
        refundExt.setFromOrderState(refund.getFromOrderState());
        refundVO.setRefundExt(refundExt);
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
