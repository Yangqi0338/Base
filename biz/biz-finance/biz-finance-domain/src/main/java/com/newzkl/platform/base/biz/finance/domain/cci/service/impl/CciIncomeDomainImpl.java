package com.newzkl.platform.base.biz.finance.domain.cci.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.CciIncomePoolRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.CciIncomeRecordRepository;
import com.newzkl.platform.base.biz.finance.domain.cci.service.CciIncomeDomain;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolDTO;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolViewDTO;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomeRecordDTO;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomeConvertReq;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciIncomePreviewReq;
import com.newzkl.platform.base.biz.finance.model.cci.req.CciWithdrawReq;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomeConvertRes;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciIncomePreviewRes;
import com.newzkl.platform.base.biz.finance.model.cci.res.CciWithdrawRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.CciIncomeConfigVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * CCI 币换算领域服务实现
 *
 * <p>先查记录号幂等, 再锁资金池二次查重后换算并回写; A1/B2 为零按不入池处理,
 * 配置缺失或首笔初始单价非正显式失败</p>
 *
 * @author noah
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CciIncomeDomainImpl implements CciIncomeDomain {

    /**
     * 中间计算精度
     */
    private static final int CALC_SCALE = 12;

    /**
     * 单价与资金池落库精度
     */
    private static final int PRICE_SCALE = 8;

    /**
     * 数量精度
     */
    private static final int QUANTITY_SCALE = 2;

    /**
     * 金额落分精度
     */
    private static final int AMOUNT_SCALE = 2;

    /**
     * 百分数基数
     */
    private static final BigDecimal PERCENT_BASE = new BigDecimal("100");

    private final CciIncomePoolRepository cciIncomePoolRepository;
    private final CciIncomeRecordRepository cciIncomeRecordRepository;
    private final DictApi dictApi;

    /**
     * 换算单笔金额为 CCI 数量
     *
     * @param req 换算入参 (记录号/金额/发放时点)
     * @return 换算结果 (数量/使用单价/不入池标记)
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public CciIncomeConvertRes convert(CciIncomeConvertReq req) {
        validateRequest(req);
        CciIncomeRecordDTO existing = cciIncomeRecordRepository.getByRecordNo(req.getRecordNo());
        if (existing != null) {
            return toResult(existing);
        }
        CciIncomePoolDTO pool = cciIncomePoolRepository.getForUpdate();
        if (pool == null) {
            pool = initPool();
        }
        // 锁内二次查: 同记录号并发请求可能在锁池期间已由先到者落记录
        existing = cciIncomeRecordRepository.getByRecordNo(req.getRecordNo());
        if (existing != null) {
            return toResult(existing);
        }
        CciIncomeConfigVO config = dictApi.queryCciIncomeConfig();
        // A1/B2 保存时校验必须大于 0, 换算侧遇到非正按配置非法显式失败
        BigDecimal userArrivalRatio = requirePositiveRatio(
                config == null ? null : config.getUserArrivalRatio(), "用户到账比例");
        BigDecimal virtualEntryRatio = requirePositiveRatio(
                config == null ? null : config.getVirtualCapitalEntryRatio(), "虚拟资金入账比例");
        BigDecimal oldUnitPrice = resolveOldUnitPrice(pool, config);
        BigDecimal capitalEntryRatio = requireRatio(config.getCapitalEntryRatio(), "资金入账比例");
        BigDecimal amount = req.getAmount().getAmount();
        BigDecimal newTotalCapital = pool.getTotalCapital().add(amount.multiply(percent(capitalEntryRatio)));
        BigDecimal virtualAdded = amount.multiply(percent(virtualEntryRatio))
                .divide(oldUnitPrice, CALC_SCALE, RoundingMode.HALF_UP);
        BigDecimal newVirtualCapital = pool.getVirtualCapital().add(virtualAdded);
        BigDecimal newUnitPrice = newTotalCapital.divide(newVirtualCapital, CALC_SCALE, RoundingMode.HALF_UP);
        BigDecimal quantity = amount.divide(newUnitPrice, CALC_SCALE, RoundingMode.HALF_UP)
                .multiply(percent(userArrivalRatio))
                .setScale(QUANTITY_SCALE, RoundingMode.DOWN);
        BigDecimal storedOldPrice = scalePrice(oldUnitPrice);
        BigDecimal storedNewPrice = scalePrice(newUnitPrice);
        saveRecord(req, storedOldPrice, storedNewPrice, Money.of(quantity));
        pool.setTotalCapital(scalePrice(newTotalCapital));
        pool.setVirtualCapital(scalePrice(newVirtualCapital));
        cciIncomePoolRepository.update(pool);
        return buildResult(quantity, storedNewPrice);
    }

    /**
     * 按资金池单价把提现数量换算为提现金额并回写资金池
     *
     * @param req 提现入参 (幂等记录号/提现数量)
     * @return 提现结果 (数量/单价/金额/手续费/到账金额/新单价)
     */
    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public CciWithdrawRes withdraw(CciWithdrawReq req) {
        validateWithdrawRequest(req);
        CciIncomePoolDTO pool = cciIncomePoolRepository.getForUpdate();
        ThrowsException.isTrue(pool == null || pool.getVirtualCapital() == null
                        || pool.getVirtualCapital().signum() <= 0,
                BaseErrorCode.CUSTOM, "CCI资金池未初始化或单价不可用");
        CciIncomeConfigVO config = dictApi.queryCciIncomeConfig();
        BigDecimal feeRatio = requirePercentRatio(
                config == null ? null : config.getWithdrawFeeRatio(), "提现手续费比例");
        BigDecimal capitalPoolRatio = requirePercentRatio(
                config.getWithdrawCapitalPoolRatio(), "提现进入资金池比例");
        BigDecimal virtualPoolRatio = requirePercentRatio(
                config.getWithdrawVirtualPoolRatio(), "提现进入虚拟池比例");
        BigDecimal oldUnitPrice = pool.getTotalCapital()
                .divide(pool.getVirtualCapital(), CALC_SCALE, RoundingMode.HALF_UP);
        ThrowsException.isTrue(oldUnitPrice.signum() <= 0, BaseErrorCode.CUSTOM, "CCI资金池单价不可用");
        BigDecimal grossAmount = req.getQuantity().multiply(oldUnitPrice).setScale(AMOUNT_SCALE, RoundingMode.DOWN);
        ThrowsException.isTrue(grossAmount.signum() <= 0, BaseErrorCode.PARAM, "CCI提现金额不足0.01元");
        BigDecimal feeAmount = grossAmount.multiply(percent(feeRatio)).setScale(AMOUNT_SCALE, RoundingMode.DOWN);
        // 手续费与资金池无关, 到账金额为扣除手续费后的净额
        BigDecimal creditedAmount = grossAmount.subtract(feeAmount);
        ThrowsException.isTrue(creditedAmount.signum() <= 0, BaseErrorCode.PARAM, "CCI提现到账金额必须大于0");
        // 资金池按未扣手续费的全额回写
        BigDecimal newTotalCapital = pool.getTotalCapital().add(grossAmount.multiply(percent(capitalPoolRatio)));
        BigDecimal virtualAdded = grossAmount.multiply(percent(virtualPoolRatio))
                .divide(oldUnitPrice, CALC_SCALE, RoundingMode.HALF_UP);
        BigDecimal newVirtualCapital = pool.getVirtualCapital().add(virtualAdded);
        BigDecimal newUnitPrice = newTotalCapital.divide(newVirtualCapital, CALC_SCALE, RoundingMode.HALF_UP);
        pool.setTotalCapital(scalePrice(newTotalCapital));
        pool.setVirtualCapital(scalePrice(newVirtualCapital));
        cciIncomePoolRepository.update(pool);
        log.info("[finance][cci] CCI币提现 bizNo={} quantity={} unitPrice={} gross={} fee={} credited={} S={} V={}",
                req.getBizNo(), req.getQuantity(), scalePrice(oldUnitPrice), grossAmount, feeAmount,
                creditedAmount, pool.getTotalCapital(), pool.getVirtualCapital());
        return buildWithdrawResult(req.getQuantity(), oldUnitPrice, grossAmount, feeAmount, creditedAmount,
                newUnitPrice);
    }

    /**
     * 只读预览金额对应的 CCI 预算数量
     *
     * <p>与发放同公式、同参数来源, 按当前资金池快照逐笔独立计算;
     * 不加锁、不写资金池、不落换算记录; 预算数量与发放时点重算的实际数量可以不一致</p>
     *
     * @param req 预览入参 (金额列表)
     * @return 与入参等长的数量列表 (两位小数向下取整)
     */
    @Override
    public CciIncomePreviewRes preview(CciIncomePreviewReq req) {
        validatePreviewRequest(req);
        CciIncomePoolDTO pool = cciIncomePoolRepository.get();
        CciIncomePoolDTO snapshot = new CciIncomePoolDTO();
        snapshot.setTotalCapital(pool == null || pool.getTotalCapital() == null
                ? BigDecimal.ZERO : pool.getTotalCapital());
        snapshot.setVirtualCapital(pool == null || pool.getVirtualCapital() == null
                ? BigDecimal.ZERO : pool.getVirtualCapital());
        CciIncomeConfigVO config = dictApi.queryCciIncomeConfig();
        BigDecimal userArrivalRatio = requirePositiveRatio(
                config == null ? null : config.getUserArrivalRatio(), "用户到账比例");
        BigDecimal virtualEntryRatio = requirePositiveRatio(
                config == null ? null : config.getVirtualCapitalEntryRatio(), "虚拟资金入账比例");
        BigDecimal capitalEntryRatio = requireRatio(config.getCapitalEntryRatio(), "资金入账比例");
        BigDecimal oldUnitPrice = resolveOldUnitPrice(snapshot, config);
        List<BigDecimal> quantities = new ArrayList<>(req.getAmounts().size());
        for (Money amount : req.getAmounts()) {
            // 逐笔基于同一池快照独立计算, 不累加回写
            BigDecimal amountValue = amount.getAmount();
            BigDecimal newTotalCapital = snapshot.getTotalCapital()
                    .add(amountValue.multiply(percent(capitalEntryRatio)));
            BigDecimal newVirtualCapital = snapshot.getVirtualCapital()
                    .add(amountValue.multiply(percent(virtualEntryRatio))
                            .divide(oldUnitPrice, CALC_SCALE, RoundingMode.HALF_UP));
            BigDecimal newUnitPrice = newTotalCapital.divide(newVirtualCapital, CALC_SCALE, RoundingMode.HALF_UP);
            quantities.add(amountValue.divide(newUnitPrice, CALC_SCALE, RoundingMode.HALF_UP)
                    .multiply(percent(userArrivalRatio))
                    .setScale(QUANTITY_SCALE, RoundingMode.DOWN));
        }
        CciIncomePreviewRes res = new CciIncomePreviewRes();
        res.setQuantities(quantities);
        return res;
    }

    /**
     * 查询资金池展示快照
     *
     * <p>只读快照不加锁; 池行缺失按 S=0、V=0 处理, 单价回落配置初始单价 D1</p>
     *
     * @return 资金池快照 (S / V / 单价)
     */
    @Override
    public CciIncomePoolViewDTO poolSnapshot() {
        CciIncomePoolDTO pool = cciIncomePoolRepository.get();
        BigDecimal totalCapital = pool == null || pool.getTotalCapital() == null
                ? BigDecimal.ZERO : pool.getTotalCapital();
        BigDecimal virtualCapital = pool == null || pool.getVirtualCapital() == null
                ? BigDecimal.ZERO : pool.getVirtualCapital();
        CciIncomePoolViewDTO view = new CciIncomePoolViewDTO();
        view.setTotalCapital(totalCapital);
        view.setVirtualCapital(virtualCapital);
        view.setUnitPrice(resolveDisplayUnitPrice(totalCapital, virtualCapital));
        return view;
    }

    /**
     * 解析展示单价: V 大于 0 取 S/V, 否则取配置初始单价
     *
     * @param totalCapital 总资金 S
     * @param virtualCapital 虚拟资金 V
     * @return 展示单价, 初始单价未配置返回 null
     */
    private BigDecimal resolveDisplayUnitPrice(BigDecimal totalCapital, BigDecimal virtualCapital) {
        if (virtualCapital.signum() > 0) {
            return totalCapital.divide(virtualCapital, PRICE_SCALE, RoundingMode.HALF_UP);
        }
        CciIncomeConfigVO config = dictApi.queryCciIncomeConfig();
        Money initialUnitPrice = config == null ? null : config.getInitialUnitPrice();
        if (Money.isNull(initialUnitPrice)) {
            return null;
        }
        return scalePrice(initialUnitPrice.getAmount());
    }

    /**
     * 校验换算入参
     *
     * @param req 换算入参
     */
    private void validateRequest(CciIncomeConvertReq req) {
        ThrowsException.isNull(req, BaseErrorCode.PARAM, "CCI换算入参不能为空");
        ThrowsException.isTrue(StrUtil.isBlank(req.getRecordNo()), BaseErrorCode.PARAM,
                "CCI换算记录号不能为空");
        ThrowsException.isTrue(Money.isNull(req.getAmount()) || !req.getAmount().greaterThan(Money.ZERO),
                BaseErrorCode.PARAM, "CCI换算金额必须大于0");
    }

    /**
     * 校验预览入参
     *
     * @param req 预览入参
     */
    private void validatePreviewRequest(CciIncomePreviewReq req) {
        ThrowsException.isNull(req, BaseErrorCode.PARAM, "CCI预览入参不能为空");
        ThrowsException.isTrue(CollUtil.isEmpty(req.getAmounts()), BaseErrorCode.PARAM,
                "CCI预览金额列表不能为空");
        for (Money amount : req.getAmounts()) {
            ThrowsException.isTrue(Money.isNull(amount) || !amount.greaterThan(Money.ZERO),
                    BaseErrorCode.PARAM, "CCI预览金额必须大于0");
        }
    }

    /**
     * 校验提现入参
     *
     * @param req 提现入参
     */
    private void validateWithdrawRequest(CciWithdrawReq req) {
        ThrowsException.isNull(req, BaseErrorCode.PARAM, "CCI提现入参不能为空");
        ThrowsException.isTrue(StrUtil.isBlank(req.getBizNo()), BaseErrorCode.PARAM, "CCI提现幂等号不能为空");
        ThrowsException.isTrue(req.getQuantity() == null || req.getQuantity().signum() <= 0,
                BaseErrorCode.PARAM, "CCI提现数量必须大于0");
        ThrowsException.isTrue(req.getQuantity().stripTrailingZeros().scale() > QUANTITY_SCALE,
                BaseErrorCode.PARAM, "CCI提现数量最多两位小数");
    }

    /**
     * 校验并返回 0-100 百分数比例配置
     *
     * @param ratio 比例
     * @param fieldName 配置项名称
     * @return 比例
     */
    private BigDecimal requirePercentRatio(BigDecimal ratio, String fieldName) {
        ThrowsException.isNull(ratio, BaseErrorCode.PARAM, "CCI入账逻辑配置缺少" + fieldName);
        ThrowsException.isTrue(ratio.signum() < 0 || ratio.compareTo(PERCENT_BASE) > 0,
                BaseErrorCode.PARAM, "CCI入账逻辑配置" + fieldName + "必须在0-100之间");
        return ratio;
    }

    /**
     * 组装提现结果
     *
     * @param quantity 提现数量
     * @param oldUnitPrice 提现前单价
     * @param grossAmount 提现金额
     * @param feeAmount 手续费
     * @param creditedAmount 到账金额
     * @param newUnitPrice 提现后单价
     * @return 提现结果
     */
    private CciWithdrawRes buildWithdrawResult(BigDecimal quantity, BigDecimal oldUnitPrice,
                                               BigDecimal grossAmount, BigDecimal feeAmount,
                                               BigDecimal creditedAmount, BigDecimal newUnitPrice) {
        CciWithdrawRes res = new CciWithdrawRes();
        res.setQuantity(quantity);
        res.setUnitPrice(scalePrice(oldUnitPrice));
        res.setGrossAmount(Money.of(grossAmount));
        res.setFeeAmount(Money.of(feeAmount));
        res.setCreditedAmount(Money.of(creditedAmount));
        res.setNewUnitPrice(scalePrice(newUnitPrice));
        return res;
    }

    /**
     * 初始化资金池单行
     *
     * <p>首次换算并发初始化时, 唯一键冲突方复用先到者已落地的行</p>
     *
     * @return 已加锁的资金池
     */
    private CciIncomePoolDTO initPool() {
        CciIncomePoolDTO pool = new CciIncomePoolDTO();
        pool.setTotalCapital(BigDecimal.ZERO);
        pool.setVirtualCapital(BigDecimal.ZERO);
        try {
            cciIncomePoolRepository.save(pool);
        } catch (DuplicateKeyException e) {
            log.info("[finance][cci] CCI资金池已被并发初始化, 复用既有行");
        }
        CciIncomePoolDTO locked = cciIncomePoolRepository.getForUpdate();
        ThrowsException.isNull(locked, BaseErrorCode.CUSTOM, "CCI资金池初始化失败");
        return locked;
    }

    /**
     * 解析旧单价
     *
     * <p>虚拟资金大于 0 时取 S/V; 首笔取配置初始单价, 缺失或非正显式失败</p>
     *
     * @param pool 资金池
     * @param config 入账逻辑配置
     * @return 旧单价
     */
    private BigDecimal resolveOldUnitPrice(CciIncomePoolDTO pool, CciIncomeConfigVO config) {
        if (pool.getVirtualCapital() != null && pool.getVirtualCapital().signum() > 0) {
            return pool.getTotalCapital().divide(pool.getVirtualCapital(), CALC_SCALE, RoundingMode.HALF_UP);
        }
        Money initialUnitPrice = config == null ? null : config.getInitialUnitPrice();
        ThrowsException.isTrue(Money.isNull(initialUnitPrice) || initialUnitPrice.getCent() <= 0,
                BaseErrorCode.PARAM, "CCI入账逻辑配置初始单价缺失或非正");
        return initialUnitPrice.getAmount();
    }

    /**
     * 组装换算结果
     *
     * @param quantity 数量
     * @param unitPrice 使用单价
     * @return 换算结果
     */
    private CciIncomeConvertRes buildResult(BigDecimal quantity, BigDecimal unitPrice) {
        CciIncomeConvertRes res = new CciIncomeConvertRes();
        res.setQuantity(quantity);
        res.setUnitPrice(unitPrice);
        return res;
    }

    /**
     * 既有记录转换算结果
     *
     * @param record 换算记录
     * @return 换算结果
     */
    private CciIncomeConvertRes toResult(CciIncomeRecordDTO record) {
        BigDecimal quantity = record.getQuantity() == null
                ? BigDecimal.ZERO.setScale(QUANTITY_SCALE) : record.getQuantity().getAmount();
        return buildResult(quantity, record.getNewUnitPrice());
    }

    /**
     * 校验并返回必须大于 0 的比例配置
     *
     * @param ratio 比例
     * @param fieldName 配置项名称
     * @return 比例
     */
    private BigDecimal requirePositiveRatio(BigDecimal ratio, String fieldName) {
        ThrowsException.isNull(ratio, BaseErrorCode.PARAM, "CCI入账逻辑配置缺少" + fieldName);
        ThrowsException.isTrue(ratio.signum() <= 0, BaseErrorCode.PARAM,
                "CCI入账逻辑配置" + fieldName + "必须大于0");
        return ratio;
    }

    /**
     * 校验并返回比例配置
     *
     * @param ratio 比例
     * @param fieldName 配置项名称
     * @return 比例
     */
    private BigDecimal requireRatio(BigDecimal ratio, String fieldName) {
        ThrowsException.isNull(ratio, BaseErrorCode.PARAM, "CCI入账逻辑配置缺少" + fieldName);
        return ratio;
    }

    /**
     * 百分数转小数
     *
     * @param ratio 0-100 百分数
     * @return 小数比例
     */
    private BigDecimal percent(BigDecimal ratio) {
        return ratio.divide(PERCENT_BASE, CALC_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * 单价统一落库精度
     *
     * @param price 单价
     * @return 8 位小数单价
     */
    private BigDecimal scalePrice(BigDecimal price) {
        return price.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * 保存换算记录
     *
     * @param req 换算入参
     * @param oldUnitPrice 旧单价
     * @param newUnitPrice 新单价
     * @param quantity 数量
     */
    private void saveRecord(CciIncomeConvertReq req, BigDecimal oldUnitPrice, BigDecimal newUnitPrice,
                            Money quantity) {
        CciIncomeRecordDTO record = new CciIncomeRecordDTO();
        record.setRecordNo(req.getRecordNo());
        record.setAmount(req.getAmount());
        record.setOldUnitPrice(oldUnitPrice);
        record.setNewUnitPrice(newUnitPrice);
        record.setQuantity(quantity);
        record.setOccurredAt(req.getOccurredAt() == null ? LocalDateTime.now() : req.getOccurredAt());
        // 历史列兼容: 不入池边界已取消, 恒为 false
        record.setZeroApplied(false);
        cciIncomeRecordRepository.save(record);
    }
}
