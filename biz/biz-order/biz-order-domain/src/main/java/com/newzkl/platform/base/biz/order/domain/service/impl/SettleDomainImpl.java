package com.newzkl.platform.base.biz.order.domain.service.impl;


import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.order.domain.adapt.api.LocalMessageApi;
import com.newzkl.platform.base.biz.order.domain.adapt.repository.SettleRepository;
import com.newzkl.platform.base.biz.order.domain.service.SettleDomain;
import com.newzkl.platform.base.biz.order.model.dto.*;
import com.newzkl.platform.base.biz.order.model.enums.RefundSettleStateEnum;
import com.newzkl.platform.base.biz.order.model.enums.SettleRecordTypeEnum;
import com.newzkl.platform.base.biz.order.model.req.FreightSettleOrderWaitCommand;
import com.newzkl.platform.base.biz.order.model.req.ReverseSettleCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleGoodsCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleOrderWaitCommand;
import com.newzkl.platform.base.biz.order.model.req.SettleTypeListReq;
import com.newzkl.platform.base.biz.order.model.req.query.SettleGoodsQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleOrderWaitQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordItemQuery;
import com.newzkl.platform.base.biz.order.model.req.query.SettleRecordQuery;
import com.newzkl.platform.base.biz.order.model.res.RevokeWaitSettleRes;
import com.newzkl.platform.base.biz.order.model.res.ReverseSettleRes;
import com.newzkl.platform.base.biz.order.model.vo.*;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.core.utils.generator.SnowflakeGenerator;
import com.newzkl.platform.base.common.ddd.facade.SettlementConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.RefundEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
* 结算商品信息表
* @author fang
*/
@Service
@RequiredArgsConstructor
public class SettleDomainImpl implements SettleDomain {

    /**
     * 待结算类型: 商品
     */
    private static final int SETTLE_WAIT_TYPE_GOODS = 0;
    /**
     * 待结算类型: 运费
     */
    private static final int SETTLE_WAIT_TYPE_FREIGHT = 1;
    /**
     * 待结算类型: 售后冲正 (反向结算)
     */
    private static final int SETTLE_WAIT_TYPE_REVERSE = 2;

    private final SettleRepository settleRepository;
    private final LocalMessageApi localMessageApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long settleGoodsSave(SettleGoodsCommand settleGoodsCommand) {
        SettleGoods settleGoods = TransferUtils.transfer(settleGoodsCommand, SettleGoods::new);
        settleGoods.init();
        return settleRepository.settleGoodsSave(settleGoods);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExecuteSettleRes executeSettle(Long supplierId, SettlementConfigVO settlementConfigRpcVO, List<SettleGoodsVO> settleGoodsVOList, LocalDateTime settleTime) {
        ExecuteSettleRes res = new ExecuteSettleRes();
        if (settlementConfigRpcVO.getOrderType().getCode() > 1){
            return res;
        }
        // 查询待结算订单
        List<Long> spuIdList = settleGoodsVOList.stream().map(SettleGoodsVO::getSpuId).collect(Collectors.toList());
        Map<Long, SettleGoodsVO> settleGoodsVOMap = settleGoodsVOList.stream().collect(Collectors.toMap(SettleGoodsVO::getSpuId, Function.identity()));
        List<SettleOrderWaitVO> settleOrderWaitVOList = settleRepository.queryWaitSettleOrder(spuIdList);
        if(ObjectUtil.isEmpty(settleOrderWaitVOList)){
            // 更新结算商品信息表
            for (Long spuId : spuIdList) {
                SettleGoodsVO settleGoodsVO = settleGoodsVOMap.get(spuId);
                LocalDateTime nextSettleTime = getNextSettleTime(settleGoodsVO, settlementConfigRpcVO);
                boolean result = settleRepository.settleGoodsEditForExecuteEmptySettle(supplierId, spuId, nextSettleTime);
                if(!result){
                    ThrowsException.exception(BaseErrorCode.PARAM, "供应商商品结算配置不存在:supplierId:"+supplierId+":spuId:"+spuId);
                }
            }
            return res;
        }
        // 正向待结算行 (type=0/1, 含历史 type 为空) 与反向行 (type=2) 分离: 反向行单独出反向结算单
        List<SettleOrderWaitVO> goodsWaitList = settleOrderWaitVOList.stream()
                .filter(item -> item.getType() == null || SETTLE_WAIT_TYPE_REVERSE != item.getType())
                .collect(Collectors.toList());
        List<SettleOrderWaitVO> reverseWaitList = settleOrderWaitVOList.stream()
                .filter(item -> item.getType() != null && SETTLE_WAIT_TYPE_REVERSE == item.getType())
                .collect(Collectors.toList());
        Money netSettleMoney = Money.ZERO;
        // 正向结算: 商品 + 运费
        if (ObjectUtils.isNotEmpty(goodsWaitList)) {
            ExecuteSettleRes normalRes = settleNormalOrderWait(supplierId, settleGoodsVOList, settleGoodsVOMap, goodsWaitList, settlementConfigRpcVO, settleTime);
            netSettleMoney = netSettleMoney.add(normalRes.getSettleMoneyTotal());
            res.setSettleRecordCode(normalRes.getSettleRecordCode());
        }
        // 售后冲正: 生成独立反向结算单 (金额为负), 与原单净额即为实际应结额
        if (ObjectUtils.isNotEmpty(reverseWaitList)) {
            ExecuteSettleRes reverseRes = settleReverseOrderWait(supplierId, reverseWaitList, settleTime);
            netSettleMoney = netSettleMoney.add(reverseRes.getSettleMoneyTotal());
            res.setReverseSettleRecordCode(reverseRes.getSettleRecordCode());
            res.setReverseSettleMoneyTotal(reverseRes.getSettleMoneyTotal());
            if (StrUtil.isBlank(res.getSettleRecordCode())) {
                res.setSettleRecordCode(reverseRes.getSettleRecordCode());
            }
        }
        res.setSettleMoneyTotal(netSettleMoney);
        return res;
    }

    /**
     * 正向结算 (商品 + 运费)
     *
     * <p>按 SPU 汇总 pending 待结算行生成正常结算单, 并推进 {@code settle_goods} 下次结算时间;
     * 成功后把本批待结算行置为已结算并回填结算单 ID。</p>
     *
     * @param supplierId            供应商 ID
     * @param settleGoodsVOList     本批待结算商品计划
     * @param settleGoodsVOMap      SPU → 结算计划
     * @param goodsWaitList         正向待结算行 (type=0/1)
     * @param settlementConfigRpcVO 供应商结算配置
     * @param settleTime            结算时间
     * @return 正常结算单号与正向结算金额
     */
    private ExecuteSettleRes settleNormalOrderWait(Long supplierId, List<SettleGoodsVO> settleGoodsVOList,
                                                   Map<Long, SettleGoodsVO> settleGoodsVOMap,
                                                   List<SettleOrderWaitVO> goodsWaitList,
                                                   SettlementConfigVO settlementConfigRpcVO,
                                                   LocalDateTime settleTime) {
        Long settleRecordId = SnowflakeGenerator.getSnowflakeId();
        // 准备数据
        Money settleMoneyTotal = Money.ZERO;
        Money settleGoodsTotal = Money.ZERO;
        Money settleFreightTotal = Money.ZERO;
        Integer settleSkuCountTotal = 0;
        List<Long> spuIdList = settleGoodsVOList.stream().map(SettleGoodsVO::getSpuId).collect(Collectors.toList());
        // 组装待结算商品信息
        Map<Long, Money> spuMoney = new HashMap<>();
        Map<Long, Integer> spuSkuCount = new HashMap<>();
        List<Long> settleOrderWaitIdList = goodsWaitList.stream().map(SettleOrderWaitVO::getId).collect(Collectors.toList());
        //商品待结算记录
        Map<Long, List<SettleOrderWaitVO>> spuSettleOrderWaitVOMap = goodsWaitList.stream()
                .collect(Collectors.groupingBy(SettleOrderWaitVO::getSpuId));
        List<SettleRecordItemDTO> settleRecordItems = new ArrayList<>();
        //处理商品结算
        for (Long spuId : spuSettleOrderWaitVOMap.keySet()) {
            // 准备结算信息
            int spuSettleSkuCount = 0;
            Money spuSettleMoney = Money.ZERO;
            List<SettleOrderWaitVO> spuSettleOrderWaitVOList = spuSettleOrderWaitVOMap.get(spuId);
            Map<Integer, List<SettleOrderWaitVO>> collect = spuSettleOrderWaitVOList.stream()
                    .collect(Collectors.groupingBy(item -> item.getType() == null ? SETTLE_WAIT_TYPE_GOODS : item.getType()));
            List<SettleOrderWaitVO> skuOrder = collect.get(SETTLE_WAIT_TYPE_GOODS);
            List<SettleOrderWaitVO> freight = collect.get(SETTLE_WAIT_TYPE_FREIGHT);
            //处理 skuOrder
            List<Map<String,Object>> skuSettleInfos = new ArrayList<>();
            if(ObjectUtils.isNotEmpty(skuOrder)){
                List<SettleOrderWaitVO> collect1 = skuOrder.stream().filter(item -> item.getRefundState() == null || item.getRefundState() == RefundEnum.State.CHANNEL_WAIT).collect(Collectors.toList());
                if(ObjectUtils.isNotEmpty(collect1)){
                    Map<Long, List<SettleOrderWaitVO>> skuOrderMap = collect1.stream().collect(Collectors.groupingBy(SettleOrderWaitVO::getSkuId));
                    for (Long skuId : skuOrderMap.keySet()) {
                        List<SettleOrderWaitVO> skuOrders = skuOrderMap.get(skuId);
                        Map<String,Object> skuSettleInfo = new HashMap<>();
                        int skuNum = skuOrders.stream().mapToInt(SettleOrderWaitVO::getSkuCount).sum();
                        Money skuAmount = Money.sumBy(skuOrders, SettleOrderWaitVO::getOrderMoney);
                        String skuName = skuOrders.get(0).getSkuName();
                        skuSettleInfo.put("skuName",skuName);
                        skuSettleInfo.put("skuNum",skuNum);
                        skuSettleInfo.put("skuAmount",skuAmount);
                        skuSettleInfos.add(skuSettleInfo);
                        spuSettleSkuCount = spuSettleSkuCount + skuNum;
                        spuSettleMoney = spuSettleMoney.add(skuAmount);
                        settleGoodsTotal = settleGoodsTotal.add(skuAmount);
                    }
                }
            }
            //处理 freight
            Money spuFreightAmount = Money.ZERO;
            if (freight != null && freight.size() > 0){
                spuFreightAmount = Money.sumBy(freight, SettleOrderWaitVO::getOrderMoney);
            }
            //聚合
            SettleOrderWaitVO settleOrderWaitVO1 = spuSettleOrderWaitVOList.get(0);
            SettleRecordItemDTO settleRecordItem = new SettleRecordItemDTO();
            settleRecordItem.setId(SnowflakeGenerator.getSnowflakeId());
            settleRecordItem.setSettleRecordId(settleRecordId);
            settleRecordItem.setSpuId(spuId);
            settleRecordItem.setSpuName(settleOrderWaitVO1.getSpuName());
            settleRecordItem.setSpuImg(settleOrderWaitVO1.getSpuImg());
            settleRecordItem.setSkuSettleDetail(JSONUtil.toJsonStr(skuSettleInfos));
            settleRecordItem.setSettleMoney(spuSettleMoney);
            settleRecordItem.setSpuFreight(spuFreightAmount);
            settleRecordItem.setSettleGoodsNum(spuSettleSkuCount);
            settleRecordItems.add(settleRecordItem);
            spuMoney.put(spuId, spuSettleMoney);
            spuSkuCount.put(spuId, spuSettleSkuCount);
            settleMoneyTotal = settleMoneyTotal.add(spuSettleMoney).add(settleRecordItem.getSpuFreight());
            settleFreightTotal = settleFreightTotal.add(settleRecordItem.getSpuFreight());
            settleSkuCountTotal = settleSkuCountTotal + spuSettleSkuCount;
        }
        // 更新结算商品信息表
        for (Long spuId : spuIdList) {
            SettleGoodsVO settleGoodsVO = settleGoodsVOMap.get(spuId);
            LocalDateTime nextSettleTime = getNextSettleTime(settleGoodsVO, settlementConfigRpcVO);
            Money editSpuSettleMoney = spuMoney.get(spuId);
            boolean result = settleRepository.settleGoodsEditForExecuteSettle(supplierId, spuId, editSpuSettleMoney, spuSkuCount.get(spuId) == null?0:spuSkuCount.get(spuId), nextSettleTime);
            if(!result){
                ThrowsException.exception(BaseErrorCode.PARAM, "供应商商品结算配置错误:supplierId:"+supplierId+":spuId:"+spuId);
            }
        }
        // 更新待结算订单表 (仅正向行)
        settleRepository.settleOrderWaitEditForExecuteSettle(settleOrderWaitIdList, CommonEnum.YesOrNo.YES, settleTime, settleRecordId);
        // 追加结算记录
        SettleRecordDTO settleRecord = new SettleRecordDTO();
        settleRecord.setId(settleRecordId);
        settleRecord.setCode(generateSettleRecordCode());
        settleRecord.setSupplierId(supplierId);
        settleRecord.setSettleTime(settleTime);
        settleRecord.setSettleMoney(settleMoneyTotal);
        settleRecord.setSettleGoodsNum(settleSkuCountTotal);
        settleRecord.setGoodsAmount(settleGoodsTotal);
        settleRecord.setFreightAmount(settleFreightTotal);
        settleRecord.setRefundAmount(Money.ZERO);
        settleRecord.setRecordType(SettleRecordTypeEnum.NORMAL.getCode());
        settleRepository.settleRecordSave(settleRecord);
        settleRepository.settleRecordItemSaveBatch(settleRecordItems);
        // BI: 结算完成事件(逐供应商一条), 供"本月结算金额"按增量累加
        localMessageApi.publishSettleDone(settleRecord.getId(), supplierId, settleMoneyTotal, settleTime);
        return new ExecuteSettleRes(settleRecord.getCode(), settleMoneyTotal);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ExecuteSettleRes executeSettle2(Long supplierId, List<SettleOrderWaitVO> settleOrderWaitVOList, LocalDateTime settleTime) {
        ExecuteSettleRes res = new ExecuteSettleRes();
        if (ObjectUtils.isEmpty(settleOrderWaitVOList)) {
            res.setSettleMoneyTotal(Money.ZERO);
            return res;
        }
        // 正向行 (type=0/1) 生成正常结算单; 反向行 (type=2) 单独生成反向结算单
        List<SettleOrderWaitVO> goodsWaitList = settleOrderWaitVOList.stream()
                .filter(item -> item.getType() == null || SETTLE_WAIT_TYPE_REVERSE != item.getType())
                .collect(Collectors.toList());
        List<SettleOrderWaitVO> reverseWaitList = settleOrderWaitVOList.stream()
                .filter(item -> item.getType() != null && SETTLE_WAIT_TYPE_REVERSE == item.getType())
                .collect(Collectors.toList());
        Money netSettleMoney = Money.ZERO;
        String primaryRecordCode = null;
        if (ObjectUtils.isNotEmpty(goodsWaitList)) {
            ExecuteSettleRes normalRes = settleNormalOrderWaitForType2(supplierId, goodsWaitList, settleTime);
            netSettleMoney = netSettleMoney.add(normalRes.getSettleMoneyTotal());
            primaryRecordCode = normalRes.getSettleRecordCode();
        }
        if (ObjectUtils.isNotEmpty(reverseWaitList)) {
            ExecuteSettleRes reverseRes = settleReverseOrderWait(supplierId, reverseWaitList, settleTime);
            netSettleMoney = netSettleMoney.add(reverseRes.getSettleMoneyTotal());
            res.setReverseSettleRecordCode(reverseRes.getSettleRecordCode());
            res.setReverseSettleMoneyTotal(reverseRes.getSettleMoneyTotal());
            if (StrUtil.isBlank(primaryRecordCode)) {
                primaryRecordCode = reverseRes.getSettleRecordCode();
            }
        }
        res.setSettleRecordCode(primaryRecordCode);
        res.setSettleMoneyTotal(netSettleMoney);
        return res;
    }

    /**
     * 正向结算 (订单完成 N 天后路径, 无 settle_goods 推进)
     *
     * <p>与 {@link #settleNormalOrderWait} 的差别: 该路径不维护商品结算计划, 只按待结算行汇总出单。</p>
     *
     * @param supplierId   供应商 ID
     * @param goodsWaitList 正向待结算行 (type=0/1)
     * @param settleTime   结算时间
     * @return 正常结算单号与正向结算金额
     */
    private ExecuteSettleRes settleNormalOrderWaitForType2(Long supplierId, List<SettleOrderWaitVO> goodsWaitList, LocalDateTime settleTime) {
        Long settleRecordId = SnowflakeGenerator.getSnowflakeId();
        // 准备数据
        Money settleMoneyTotal = Money.ZERO;
        Money settleGoodsTotal = Money.ZERO;
        Money settleFreightTotal = Money.ZERO;
        Integer settleSkuCountTotal = 0;
        // 组装待结算商品信息
        List<Long> settleOrderWaitIdList = goodsWaitList.stream().map(SettleOrderWaitVO::getId).collect(Collectors.toList());
        //商品待结算记录
        Map<Long, List<SettleOrderWaitVO>> spuSettleOrderWaitVOMap = goodsWaitList.stream()
                .collect(Collectors.groupingBy(SettleOrderWaitVO::getSpuId));
        // 结算详情
        List<SettleRecordItemDTO> settleRecordItems = new ArrayList<>();
        //处理商品结算
        for (Long spuId : spuSettleOrderWaitVOMap.keySet()) {
            // 准备结算信息
            int spuSettleSkuCount = 0;
            Money spuSettleMoney = Money.ZERO;
            List<SettleOrderWaitVO> spuSettleOrderWaitVOList = spuSettleOrderWaitVOMap.get(spuId);
            Map<Integer, List<SettleOrderWaitVO>> collect = spuSettleOrderWaitVOList.stream()
                    .collect(Collectors.groupingBy(item -> item.getType() == null ? SETTLE_WAIT_TYPE_GOODS : item.getType()));
            List<SettleOrderWaitVO> skuOrder = collect.get(SETTLE_WAIT_TYPE_GOODS);
            List<SettleOrderWaitVO> freight = collect.get(SETTLE_WAIT_TYPE_FREIGHT);
            //处理 skuOrder
            List<Map<String,Object>> skuSettleInfos = new ArrayList<>();
            if(ObjectUtils.isNotEmpty(skuOrder)){
                List<SettleOrderWaitVO> collect1 = skuOrder.stream().filter(item -> item.getRefundState() == null || item.getRefundState() == RefundEnum.State.CHANNEL_WAIT).collect(Collectors.toList());
                if(ObjectUtils.isNotEmpty(collect1)){
                    Map<Long, List<SettleOrderWaitVO>> skuOrderMap = collect1.stream().collect(Collectors.groupingBy(SettleOrderWaitVO::getSkuId));
                    for (Long skuId : skuOrderMap.keySet()) {
                        List<SettleOrderWaitVO> skuOrders = skuOrderMap.get(skuId);
                        Map<String,Object> skuSettleInfo = new HashMap<>();
                        int skuNum = skuOrders.stream().mapToInt(SettleOrderWaitVO::getSkuCount).sum();
                        Money skuAmount = Money.sumBy(skuOrders, SettleOrderWaitVO::getOrderMoney);
                        String skuName = skuOrders.get(0).getSkuName();
                        skuSettleInfo.put("skuName",skuName);
                        skuSettleInfo.put("skuNum",skuNum);
                        skuSettleInfo.put("skuAmount",skuAmount);
                        skuSettleInfos.add(skuSettleInfo);
                        spuSettleSkuCount = spuSettleSkuCount + skuNum;
                        spuSettleMoney = spuSettleMoney.add(skuAmount);
                        settleGoodsTotal = settleGoodsTotal.add(skuAmount);
                    }
                }
            }
            //处理 freight
            Money spuFreightAmount = Money.ZERO;
            if (freight != null && freight.size() > 0){
                spuFreightAmount = Money.sumBy(freight, SettleOrderWaitVO::getOrderMoney);
            }
            //聚合
            SettleOrderWaitVO settleOrderWaitVO1 = spuSettleOrderWaitVOList.get(0);
            SettleRecordItemDTO settleRecordItem = new SettleRecordItemDTO();
            settleRecordItem.setId(SnowflakeGenerator.getSnowflakeId());
            settleRecordItem.setSettleRecordId(settleRecordId);
            settleRecordItem.setSpuId(spuId);
            settleRecordItem.setSpuName(settleOrderWaitVO1.getSpuName());
            settleRecordItem.setSpuImg(settleOrderWaitVO1.getSpuImg());
            settleRecordItem.setSkuSettleDetail(JSONUtil.toJsonStr(skuSettleInfos));
            settleRecordItem.setSettleMoney(spuSettleMoney);
            settleRecordItem.setSpuFreight(spuFreightAmount);
            settleRecordItem.setSettleGoodsNum(spuSettleSkuCount);
            settleRecordItems.add(settleRecordItem);
            settleMoneyTotal = settleMoneyTotal.add(spuSettleMoney).add(settleRecordItem.getSpuFreight());
            settleFreightTotal = settleFreightTotal.add(settleRecordItem.getSpuFreight());
            settleSkuCountTotal = settleSkuCountTotal + spuSettleSkuCount;
        }
        // 更新待结算订单表 (仅正向行)
        settleRepository.settleOrderWaitEditForExecuteSettle(settleOrderWaitIdList, CommonEnum.YesOrNo.YES, settleTime, settleRecordId);
        // 追加结算记录
        SettleRecordDTO settleRecord = new SettleRecordDTO();
        settleRecord.setId(settleRecordId);
        settleRecord.setCode(generateSettleRecordCode());
        settleRecord.setSupplierId(supplierId);
        settleRecord.setSettleTime(settleTime);
        settleRecord.setSettleMoney(settleMoneyTotal);
        settleRecord.setSettleGoodsNum(settleSkuCountTotal);
        settleRecord.setGoodsAmount(settleGoodsTotal);
        settleRecord.setFreightAmount(settleFreightTotal);
        settleRecord.setRefundAmount(Money.ZERO);
        settleRecord.setRecordType(SettleRecordTypeEnum.NORMAL.getCode());
        settleRepository.settleRecordSave(settleRecord);
        settleRepository.settleRecordItemSaveBatch(settleRecordItems);
        // BI: 结算完成事件(逐供应商一条), 供"本月结算金额"按增量累加
        localMessageApi.publishSettleDone(settleRecord.getId(), supplierId, settleMoneyTotal, settleTime);
        return new ExecuteSettleRes(settleRecord.getCode(), settleMoneyTotal);
    }

    /**
     * 反向结算: 按原结算单分组, 每组生成一张金额为负的反向结算单
     *
     * <p>冲正行金额存正数, 出单时取负 ({@code 0 - 冲正额}); 反向单 {@code record_type=1}
     * 且 {@code reverse_of_record_id} 指向被冲正的原单, 原单 + 反向单净额即为实际应结额。
     * 冲正行随后置为已结算并回填反向单 ID, 保证 job 重跑不重复出单。</p>
     *
     * @param supplierId      供应商 ID
     * @param reverseWaitList type=2 售后冲正待结算行
     * @param settleTime      结算时间
     * @return 首张反向单号与反向金额 (负数)
     */
    private ExecuteSettleRes settleReverseOrderWait(Long supplierId, List<SettleOrderWaitVO> reverseWaitList, LocalDateTime settleTime) {
        Map<Long, List<SettleOrderWaitVO>> sourceGroupMap = new LinkedHashMap<>();
        for (SettleOrderWaitVO waitVO : reverseWaitList) {
            Long sourceId = waitVO.getSourceSettleRecordId() == null ? 0L : waitVO.getSourceSettleRecordId();
            sourceGroupMap.computeIfAbsent(sourceId, key -> new ArrayList<>()).add(waitVO);
        }
        Money reverseMoneyTotal = Money.ZERO;
        String firstRecordCode = null;
        for (Map.Entry<Long, List<SettleOrderWaitVO>> entry : sourceGroupMap.entrySet()) {
            Long sourceRecordId = entry.getKey() == 0L ? null : entry.getKey();
            List<SettleOrderWaitVO> groupWaitList = entry.getValue();
            Long reverseRecordId = SnowflakeGenerator.getSnowflakeId();
            Money reverseAmount = Money.sumBy(groupWaitList, SettleOrderWaitVO::getOrderMoney);
            int skuCountTotal = groupWaitList.stream()
                    .filter(item -> item.getSkuCount() != null)
                    .mapToInt(SettleOrderWaitVO::getSkuCount)
                    .sum();
            // 追加反向结算明细 (按 SPU 聚合, 金额取负)
            settleRepository.settleRecordItemSaveBatch(buildReverseRecordItems(groupWaitList, reverseRecordId));
            // 追加反向结算记录
            SettleRecordDTO settleRecord = new SettleRecordDTO();
            settleRecord.setId(reverseRecordId);
            settleRecord.setCode(generateSettleRecordCode());
            settleRecord.setSupplierId(supplierId);
            settleRecord.setSettleTime(settleTime);
            settleRecord.setSettleMoney(Money.ZERO.subtract(reverseAmount));
            settleRecord.setSettleGoodsNum(skuCountTotal);
            settleRecord.setGoodsAmount(Money.ZERO);
            settleRecord.setFreightAmount(Money.ZERO);
            settleRecord.setRefundAmount(reverseAmount);
            settleRecord.setRecordType(SettleRecordTypeEnum.REVERSE.getCode());
            settleRecord.setReverseOfRecordId(sourceRecordId);
            settleRepository.settleRecordSave(settleRecord);
            // 冲正行置为已结算, 回填反向单 ID
            List<Long> waitIdList = groupWaitList.stream().map(SettleOrderWaitVO::getId).collect(Collectors.toList());
            settleRepository.settleOrderWaitEditForExecuteSettle(waitIdList, CommonEnum.YesOrNo.YES, settleTime, reverseRecordId);
            // BI: 反向结算金额为负, 供本月结算金额按增量回冲
            localMessageApi.publishSettleDone(reverseRecordId, supplierId, settleRecord.getSettleMoney(), settleTime);
            reverseMoneyTotal = reverseMoneyTotal.add(settleRecord.getSettleMoney());
            if (firstRecordCode == null) {
                firstRecordCode = settleRecord.getCode();
            }
        }
        return new ExecuteSettleRes(firstRecordCode, reverseMoneyTotal);
    }

    /**
     * 构建反向结算明细 (按 SPU 聚合冲正行, 金额取负)
     *
     * @param groupWaitList   同一原结算单下的冲正待结算行
     * @param reverseRecordId 反向结算单 ID
     * @return 反向结算明细列表
     */
    private List<SettleRecordItemDTO> buildReverseRecordItems(List<SettleOrderWaitVO> groupWaitList, Long reverseRecordId) {
        List<SettleRecordItemDTO> items = new ArrayList<>();
        Map<Long, List<SettleOrderWaitVO>> spuMap = groupWaitList.stream()
                .collect(Collectors.groupingBy(SettleOrderWaitVO::getSpuId, LinkedHashMap::new, Collectors.toList()));
        for (Map.Entry<Long, List<SettleOrderWaitVO>> entry : spuMap.entrySet()) {
            List<SettleOrderWaitVO> spuWaitList = entry.getValue();
            Map<Long, List<SettleOrderWaitVO>> skuMap = spuWaitList.stream()
                    .collect(Collectors.groupingBy(SettleOrderWaitVO::getSkuId, LinkedHashMap::new, Collectors.toList()));
            List<Map<String, Object>> skuSettleInfos = new ArrayList<>();
            int skuCountTotal = 0;
            Money spuReverseAmount = Money.ZERO;
            for (Map.Entry<Long, List<SettleOrderWaitVO>> skuEntry : skuMap.entrySet()) {
                List<SettleOrderWaitVO> skuWaitList = skuEntry.getValue();
                int skuNum = skuWaitList.stream()
                        .filter(item -> item.getSkuCount() != null)
                        .mapToInt(SettleOrderWaitVO::getSkuCount)
                        .sum();
                Money skuAmount = Money.sumBy(skuWaitList, SettleOrderWaitVO::getOrderMoney);
                Map<String, Object> skuSettleInfo = new HashMap<>();
                skuSettleInfo.put("skuName", skuWaitList.get(0).getSkuName());
                skuSettleInfo.put("skuNum", skuNum);
                // 反向金额取负, 与原结算明细正数对账
                skuSettleInfo.put("skuAmount", Money.ZERO.subtract(skuAmount));
                skuSettleInfos.add(skuSettleInfo);
                skuCountTotal = skuCountTotal + skuNum;
                spuReverseAmount = spuReverseAmount.add(skuAmount);
            }
            SettleOrderWaitVO first = spuWaitList.get(0);
            SettleRecordItemDTO item = new SettleRecordItemDTO();
            item.setId(SnowflakeGenerator.getSnowflakeId());
            item.setSettleRecordId(reverseRecordId);
            item.setSpuId(entry.getKey());
            item.setSpuName(first.getSpuName());
            item.setSpuImg(first.getSpuImg());
            item.setSkuSettleDetail(JSONUtil.toJsonStr(skuSettleInfos));
            item.setSettleMoney(Money.ZERO.subtract(spuReverseAmount));
            item.setSpuFreight(Money.ZERO);
            item.setSettleGoodsNum(skuCountTotal);
            items.add(item);
        }
        return items;
    }

    private LocalDateTime getNextSettleTime(SettleGoodsVO settleGoodsVO, SettlementConfigVO settlementConfigRpcVO) {
        EarningsEnum.DataType dataType = settlementConfigRpcVO.getDataType();
        Integer dataNumber = getDataNumber(settlementConfigRpcVO.getDataType(), settlementConfigRpcVO.getDataOne(), settlementConfigRpcVO.getDataTow());
        LocalDateTime nextSettleTime = getNextSettleTime(DateUtil.date(settleGoodsVO.getNextSettleTime()),dataType, dataNumber);
        return nextSettleTime;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void settleOrderWaitSave(List<SettleOrderWaitCommand> settleOrderWaitCommandList, EarningsEnum.SettleType settleType) {
        List<SettleOrderWait> settleOrderWaitList = new ArrayList<>();
        for (SettleOrderWaitCommand skuOrderVO : settleOrderWaitCommandList) {
            SettleOrderWait settleOrderWait = new SettleOrderWait();
            settleOrderWait.init();
            settleOrderWait.setId(SnowflakeGenerator.getSnowflakeId());
            settleOrderWait.setOrderNo(skuOrderVO.getOrderNo());
            settleOrderWait.setSupplierId(skuOrderVO.getSupplierId());
            settleOrderWait.setSkuOrderId(skuOrderVO.getSkuOrderId());
            settleOrderWait.setType(skuOrderVO.getType());
            settleOrderWait.setOrderMoney(skuOrderVO.getOrderMoney());
            settleOrderWait.setSpuId(skuOrderVO.getSpuId());
            settleOrderWait.setSkuId(skuOrderVO.getSkuId());
            settleOrderWait.setSkuCount(skuOrderVO.getSkuCount());
            settleOrderWait.setRefundId(skuOrderVO.getRefundId());
            // settleType == COMPLETE_DELAY(2): 订单完成后 N 天结算, N 取供应商 orderTypeDay
            if(EarningsEnum.SettleType.COMPLETE_DELAY == settleType){
                // 迁移: 原 domain 直连 new-scm ScmDateUtil.dayNumForStamp(违跨服务域), 内联结算时间戳(当前毫秒 + N 天)
                Integer settleDayNum = settleRepository.querySupplierSettleConfig(skuOrderVO.getSupplierId());
                Long time = System.currentTimeMillis() + settleDayNum * 86400000L;
                settleOrderWait.setSettleTimeNode(time);
                settleRepository.alterWaitSettleFreightTimeNode(skuOrderVO.getOrderNo(),time);
            }else {
                settleOrderWait.setSettleTimeNode(0L);
            }
            settleOrderWaitList.add(settleOrderWait);
        }
        settleRepository.settleOrderWaitSaveBatch(settleOrderWaitList);
    }

    @Override
    public Page<SettleGoodsVO> settleGoodsVOList(SettleGoodsQuery settleGoodsQuery) {
        return settleRepository.settleGoodsVOList(settleGoodsQuery);
    }

    @Override
    public void freightSettleOrderWaitSave(List<FreightSettleOrderWaitCommand> freightSettleOrderWaitCommands, EarningsEnum.SettleType settleOrderType) {
        List<SettleOrderWait> settleOrderWaitList = new ArrayList<>();
        for (FreightSettleOrderWaitCommand item : freightSettleOrderWaitCommands) {
            SettleOrderWait settleOrderWait = new SettleOrderWait();
            settleOrderWait.init();
            settleOrderWait.setId(SnowflakeGenerator.getSnowflakeId());
            settleOrderWait.setOrderNo(item.getOrderNo());
            settleOrderWait.setSupplierId(item.getSupplierId());
            settleOrderWait.setSkuOrderId(0L);
            settleOrderWait.setType(1);
            settleOrderWait.setSpuId(item.getSpuId());
            settleOrderWait.setOrderMoney(item.getAmount());
            settleOrderWait.setSkuCount(1);
            if (EarningsEnum.SettleType.COMPLETE_DELAY == settleOrderType){
                settleOrderWait.setSettleTimeNode(-1L);
            }else {
                settleOrderWait.setSettleTimeNode(0L);
            }
            settleOrderWaitList.add(settleOrderWait);
        }
        settleRepository.settleOrderWaitSaveBatch(settleOrderWaitList);
    }

    @Override
    public Page<SettleRecordVO> settleRecordVOList(SettleRecordQuery settleRecordQuery) {
        return settleRepository.settleRecordVOList(settleRecordQuery);
    }

    @Override
    public Page<SettleRecordItemVO> settleRecordItemPage(SettleRecordItemQuery settleRecordItemQuery) {
        Page<SettleRecordItemDTO> itemPage = settleRepository.settleRecordItemPage(settleRecordItemQuery);
        return TransferUtils.transferPage(itemPage, SettleRecordItemVO::new);
    }

    @Override
    public List<SettleOrderWaitVO> settleTypeList(SettleTypeListReq settleTypeList) {
        return settleRepository.settleTypeList(settleTypeList);
    }

    @Override
    public SettleRecordVO settleRecordVO(Long settleRecordId) {
        return settleRepository.settleRecordVO(settleRecordId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReverseSettleRes createReverseSettle(ReverseSettleCommand command) {
        checkReverseSettleCommand(command);
        // 幂等: 同一售后单同一 SKU 只允许一条冲正行 (refundId + skuId + type=2)
        SettleOrderWaitQuery existQuery = new SettleOrderWaitQuery();
        existQuery.setRefundId(command.getRefundId());
        existQuery.setSkuId(command.getSkuId());
        existQuery.setType(SETTLE_WAIT_TYPE_REVERSE);
        List<SettleOrderWaitVO> existList = settleRepository.querySettleOrderWait(existQuery);
        if (ObjectUtil.isNotEmpty(existList)) {
            SettleOrderWaitVO exist = existList.get(0);
            return ReverseSettleRes.existed(exist.getId(), null);
        }
        // 原结算单校验: 存在且归属一致, 供反向单 reverse_of_record_id 使用
        if (command.getSourceSettleRecordId() != null) {
            SettleRecordVO sourceRecord = settleRepository.settleRecordVO(command.getSourceSettleRecordId());
            if (sourceRecord == null) {
                throw new PlatformException(BaseErrorCode.PARAM, "原结算单不存在:" + command.getSourceSettleRecordId());
            }
            if (sourceRecord.getSupplierId() != null && !sourceRecord.getSupplierId().equals(command.getSupplierId())) {
                throw new PlatformException(BaseErrorCode.PARAM, "原结算单与供应商不匹配:supplierId:" + command.getSupplierId());
            }
        }
        // 次日 0 点生效: 当日已出的结算单不可再改, 由每日结算 job 按 settle_time_node < now 捞取
        Long settleTimeNode = startDayNumForStamp(DateUtil.date(), 1).getTime();
        SettleOrderWait settleOrderWait = new SettleOrderWait();
        settleOrderWait.init();
        settleOrderWait.setId(SnowflakeGenerator.getSnowflakeId());
        settleOrderWait.setOrderNo(command.getOrderNo());
        settleOrderWait.setSkuOrderId(command.getSkuOrderId());
        settleOrderWait.setSupplierId(command.getSupplierId());
        settleOrderWait.setSpuId(command.getSpuId());
        settleOrderWait.setSkuId(command.getSkuId());
        settleOrderWait.setSkuCount(command.getSkuCount() == null ? 1 : command.getSkuCount());
        settleOrderWait.setType(SETTLE_WAIT_TYPE_REVERSE);
        // 冲正金额存正数, 出反向单时取负 (见 settleReverseOrderWait)
        settleOrderWait.setOrderMoney(command.getReverseAmount());
        settleOrderWait.setRefundId(command.getRefundId());
        settleOrderWait.setRefundState(command.getRefundState() == null ? RefundEnum.State.SUCCESS : command.getRefundState());
        settleOrderWait.setSourceSettleRecordId(command.getSourceSettleRecordId());
        settleOrderWait.setSettleTimeNode(settleTimeNode);
        settleRepository.settleOrderWaitSaveBatch(Collections.singletonList(settleOrderWait));
        return ReverseSettleRes.created(settleOrderWait.getId(), settleTimeNode);
    }

    @Override
    public RefundSettleStateVO queryRefundSettleState(String orderNo, Long skuId) {
        RefundSettleStateVO stateVO = new RefundSettleStateVO();
        if (StrUtil.isBlank(orderNo) || skuId == null) {
            stateVO.setState(RefundSettleStateEnum.NONE);
            stateVO.setMessage("交易单号或 SKU 为空");
            return stateVO;
        }
        SettleOrderWaitQuery query = new SettleOrderWaitQuery();
        query.setOrderNo(orderNo);
        query.setSkuId(skuId);
        List<SettleOrderWaitVO> waitList = settleRepository.querySettleOrderWait(query);
        // 已存在反向冲正行: 作为幂等提示回传
        SettleOrderWaitVO reverseWait = waitList.stream()
                .filter(item -> item.getType() != null && SETTLE_WAIT_TYPE_REVERSE == item.getType())
                .findFirst()
                .orElse(null);
        stateVO.setReverseWaitSettleId(reverseWait == null ? null : reverseWait.getId());
        // 已结算: 存在已结算且已挂结算单的正向行
        SettleOrderWaitVO settledWait = waitList.stream()
                .filter(item -> item.getType() != null && SETTLE_WAIT_TYPE_GOODS == item.getType())
                .filter(item -> CommonEnum.YesOrNo.YES == item.getSettleState() && item.getSettleRecordId() != null)
                .findFirst()
                .orElse(null);
        if (settledWait != null) {
            stateVO.setState(RefundSettleStateEnum.SETTLED);
            stateVO.setSettleRecordId(settledWait.getSettleRecordId());
            stateVO.setRevocable(false);
            stateVO.setMessage("已生成结算单, 售后需生成次日反向结算单");
            return stateVO;
        }
        // 待结算: 存在未结算的正向行
        SettleOrderWaitVO waiting = waitList.stream()
                .filter(item -> item.getType() != null && (SETTLE_WAIT_TYPE_GOODS == item.getType() || SETTLE_WAIT_TYPE_FREIGHT == item.getType()))
                .filter(item -> CommonEnum.YesOrNo.NO == item.getSettleState())
                .findFirst()
                .orElse(null);
        if (waiting != null) {
            stateVO.setState(RefundSettleStateEnum.WAIT_SETTLE);
            stateVO.setWaitSettleId(waiting.getId());
            stateVO.setWaitSettleType(waiting.getType());
            stateVO.setSettleRecordId(waiting.getSettleRecordId());
            stateVO.setRevocable(waiting.getSettleRecordId() == null);
            stateVO.setMessage(waiting.getSettleRecordId() == null ? "待结算, 可撤销" : "待结算行已挂结算单, 需按结算单处理");
            return stateVO;
        }
        stateVO.setState(RefundSettleStateEnum.NONE);
        stateVO.setRevocable(false);
        stateVO.setMessage("无待结算/结算记录");
        return stateVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RevokeWaitSettleRes revokeWaitSettle(String orderNo, Long skuId) {
        RevokeWaitSettleRes res = new RevokeWaitSettleRes();
        if (StrUtil.isBlank(orderNo) || skuId == null) {
            res.setMessage("交易单号或 SKU 为空, 无需撤销");
            return res;
        }
        List<Integer> positiveTypes = Arrays.asList(SETTLE_WAIT_TYPE_GOODS, SETTLE_WAIT_TYPE_FREIGHT);
        // 1. 未结算正向行: 逻辑删除 (幂等: 已删/已结算行不再命中)
        SettleOrderWaitQuery waitQuery = new SettleOrderWaitQuery();
        waitQuery.setOrderNo(orderNo);
        waitQuery.setSkuId(skuId);
        waitQuery.setTypeList(positiveTypes);
        waitQuery.setSettleState(CommonEnum.YesOrNo.NO);
        List<SettleOrderWaitVO> waitList = settleRepository.querySettleOrderWait(waitQuery);
        List<Long> revocableIds = waitList.stream()
                // 已挂结算单的待结算行不可直接删 (异常态), 交由结算单侧处理
                .filter(item -> item.getSettleRecordId() == null)
                .map(SettleOrderWaitVO::getId)
                .collect(Collectors.toList());
        // 无待撤销行时不触达仓储: 保证纯粹幂等且避免空条件 UPDATE
        int revokedCount = revocableIds.isEmpty() ? 0 : settleRepository.revokeWaitSettleOrder(revocableIds, positiveTypes);
        res.setRevokedCount(revokedCount);
        // 2. 已结算信号: 存在已结算且挂结算单的正向行
        SettleOrderWaitQuery settledQuery = new SettleOrderWaitQuery();
        settledQuery.setOrderNo(orderNo);
        settledQuery.setSkuId(skuId);
        settledQuery.setTypeList(Collections.singletonList(SETTLE_WAIT_TYPE_GOODS));
        settledQuery.setSettleState(CommonEnum.YesOrNo.YES);
        List<SettleOrderWaitVO> settledList = settleRepository.querySettleOrderWait(settledQuery);
        SettleOrderWaitVO settled = settledList.stream()
                .filter(item -> item.getSettleRecordId() != null)
                .findFirst()
                .orElse(null);
        if (settled != null) {
            res.setHasSettleRecord(true);
            res.setSettleRecordId(settled.getSettleRecordId());
            // TODO[90/09]: settle_record.pay_state 未落地, 当前无法判定是否已打款; 待落地后未打款单可作废,
            // 已打款单必须走反向结算单 (见 task 03/04)
            res.setPaid(false);
            res.setNeedReverseSettle(true);
            res.setMessage("已生成结算单, 不可撤销待结算, 需生成次日反向结算单; 打款状态待 pay_state 落地");
            return res;
        }
        res.setHasSettleRecord(false);
        res.setNeedReverseSettle(false);
        res.setPaid(false);
        res.setMessage(revokedCount > 0 ? "已撤销未结算待结算行" : "无可撤销的待结算行");
        return res;
    }

    /**
     * 校验反向结算入参
     *
     * <p>供应商/SPU/SKU 为结算 job 分组与明细聚合的必备键 (为 null 会在分组处 NPE),
     * 冲正金额必须为正数, 幂等键 refundId 必填。</p>
     *
     * @param command 反向结算创建入参
     */
    private void checkReverseSettleCommand(ReverseSettleCommand command) {
        if (command == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "反向结算入参不能为空");
        }
        if (StrUtil.isBlank(command.getOrderNo())) {
            throw new PlatformException(BaseErrorCode.PARAM, "交易单号不能为空");
        }
        if (command.getSupplierId() == null || command.getSpuId() == null || command.getSkuId() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "供应商/SPU/SKU 不能为空");
        }
        if (command.getRefundId() == null) {
            throw new PlatformException(BaseErrorCode.PARAM, "售后单ID不能为空");
        }
        if (command.getReverseAmount() == null || command.getReverseAmount().isNull() || !command.getReverseAmount().greaterThanZero()) {
            throw new PlatformException(BaseErrorCode.PARAM, "冲正金额必须大于 0");
        }
    }

    /**
     * 生成结算单号
     *
     * <p>抽为可覆写方法, 便于单测脱离 Spring 环境与业务码生成器 (后者依赖运行时配置)。</p>
     *
     * @return 结算单号
     */
    protected String generateSettleRecordCode() {
        return BusinessCodeUtil.generate(BusinessType.SETTLE_RECORD);
    }

    /**
     * 获取下次结算时间
     *
     * @param currentSettleTime  当前结算时间
     * @param settlementTimeType
     * @param settlementTimeDay
     * @return
     */
    public static LocalDateTime getNextSettleTime(DateTime currentSettleTime, EarningsEnum.DataType settlementTimeType, Integer settlementTimeDay) {
        if (EarningsEnum.DataType.MONTH_ONLY == settlementTimeType) { // 按月结算 (MONTH_ONLY) ，得到下个月的第 settlementTimeDay 天的 0 点。
            Date nextMonthDayStartTimeStamp = getNextMonthDayStartTimeStamp(settlementTimeDay);
            return DateUtil.toLocalDateTime(nextMonthDayStartTimeStamp);
        } else if (EarningsEnum.DataType.GOODS_AUDIT == settlementTimeType) {
            Date date = startDayNumForStamp(currentSettleTime, settlementTimeDay); //以当前结算时间为基准，向后推 settlementTimeDay 天（通常是 N 天后的开始时间）。返回该日期的 LocalDateTime。
            return DateUtil.toLocalDateTime(date); // 典型场景：审核通过后“X 天后结算”，比如配置 settlementTimeDay = 7，表示审核 7 天后进入结算。
        } else {
            throw new PlatformException(BaseErrorCode.PARAM);
        }
    }

    public static Integer getDataNumber(EarningsEnum.DataType dataType, String dataOne, String dataTow) {
        if (EarningsEnum.DataType.MONTH_ONLY == dataType) {
            return Integer.parseInt(dataOne);
        } else if (EarningsEnum.DataType.GOODS_AUDIT == dataType) {
            return Integer.parseInt(dataTow);
        } else {
            throw new PlatformException(BaseErrorCode.PARAM, "供应商的结算配置错误");
        }
    }

    /**
     * 获取 N天之后0点的时间戳
     *
     * @param date
     * @param num
     * @return
     */
    public static Date startDayNumForStamp(DateTime date, Integer num) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        calendar.add(Calendar.DAY_OF_MONTH, num);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }

    /**
     * 获取下个月指定日期的开始时间
     **/
    public static Date getNextMonthDayStartTimeStamp(Integer day) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(new Date());
        calendar.add(Calendar.MONTH, 1);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.DAY_OF_MONTH, day);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }
}
