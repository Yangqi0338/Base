package com.newzkl.platform.base.biz.sys.action.controller;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.sys.domain.service.DictDomain;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.market.FissionEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
import com.newzkl.platform.base.common.ddd.facade.CciIncomeConfigVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.CustomerServiceConfigVO;
import com.newzkl.platform.base.common.ddd.facade.FissionConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.facade.PurseConfigVO;
import com.newzkl.platform.base.biz.sys.model.dict.req.DictReq;
import com.newzkl.platform.base.biz.sys.model.dict.res.DictRes;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import com.newzkl.platform.base.common.ddd.action.auth.FuncPermission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 平台-配置控制器
 *
 * @author KC
 */
@RestController("sysConfigController")
@RequestMapping("/admin/config")
@RequiredArgsConstructor
@Slf4j
@FuncPermission("平台配置")
public class ConfigController {

    private static final BigDecimal MAX_PERCENT = new BigDecimal("100");

    private final DictDomain dictDomain;

    /**
     * 订单配置查询
     *
     * <p>字典 JSON 中充值上下限 {@code rechargeMinAmount}/{@code rechargeMaxAmount} 以<b>分</b>存储,
     * 反序列化统一走 {@link OrderConfigVO#dictValueToMoney(Object)} 按分还原, 禁止按元解释。</p>
     *
     * @return 订单配置, 字典未配置时返回全空对象
     */
    @PostMapping("/orderGet")
    public PlatformResult<OrderConfigVO> orderGet() {
        DictRes dictRes = dictDomain.dictVOByCode(DictEnum.Key.ORDER_CONFIG.getCode());
        if (dictRes == null || StrUtil.isEmpty(dictRes.getValue())) {
            return PlatformResult.success(new OrderConfigVO());
        }
        OrderConfigVO orderConfig = new OrderConfigVO();
        try {
            JSONObject raw = JSONUtil.parseObj(dictRes.getValue());
            orderConfig = raw.toBean(OrderConfigVO.class);
            // Money 字段按「分」还原 (HuTool toBean 对数字按元处理, 与字典口径不符)
            orderConfig.setRechargeMinAmount(OrderConfigVO.dictValueToMoney(raw.get("rechargeMinAmount")));
            orderConfig.setRechargeMaxAmount(OrderConfigVO.dictValueToMoney(raw.get("rechargeMaxAmount")));
        } catch (Exception e) {
            log.warn("[sys][config] 订单配置字典值解析失败, 返回空配置", e);
        }
        return PlatformResult.success(orderConfig);
    }

    /**
     * 订单配置修改
     *
     * <p>回环必须保持「分」口径: {@code OrderConfigVO} 两个 Money 字段由 HuTool 序列化会变成元字符串
     * (如 "1.00"), 若原样写回字典, 财务侧按分读取会把 1 元放大 100 倍; 故显式取 {@code getCent()}
     * 覆盖为分值 long (见 {@link OrderConfigVO#moneyToDictCent(Money)}), 保证
     * {@code orderGet → orderSet} 后 cent 不变。</p>
     *
     * @param orderConfigVO 订单配置
     * @return 空结果
     */
    @PostMapping("/orderSet")
    @FuncPermission("订单配置修改")
    public PlatformResult<Void> orderSet(@RequestBody OrderConfigVO orderConfigVO) {
        JSONObject raw = JSONUtil.parseObj(orderConfigVO);
        // 覆盖 Money 字段: 字典存分值 long, 不能写元字符串
        Long minCent = OrderConfigVO.moneyToDictCent(orderConfigVO.getRechargeMinAmount());
        if (minCent == null) {
            raw.remove("rechargeMinAmount");
        } else {
            raw.set("rechargeMinAmount", minCent);
        }
        Long maxCent = OrderConfigVO.moneyToDictCent(orderConfigVO.getRechargeMaxAmount());
        if (maxCent == null) {
            raw.remove("rechargeMaxAmount");
        } else {
            raw.set("rechargeMaxAmount", maxCent);
        }
        DictReq dictReq = new DictReq();
        dictReq.setCode(DictEnum.Key.ORDER_CONFIG.getCode());
        dictReq.setValue(JSONUtil.toJsonStr(raw));
        dictDomain.dictSave(dictReq);
        return PlatformResult.success();
    }

    /**
     * 数智门店配置修改
     *
     * @param orderConfigVO 数智门店配置
     * @return 空结果
     */
    @PostMapping("/channelConfigSet")
    @FuncPermission("数智门店配置修改")
    public PlatformResult<Void> channelConfigSet(@RequestBody ChannelConfigVO orderConfigVO) {
        DictReq dictReq = new DictReq();
        dictReq.setCode(DictEnum.Key.CHANNEL_CONFIG.getCode());
        dictReq.setValue(JSONUtil.toJsonStr(orderConfigVO));
        dictDomain.dictSave(dictReq);
        return PlatformResult.success();
    }

    /**
     * 数智门店配置查询
     *
     * @return 数智门店配置, 字典未配置时返回全空对象
     */
    @PostMapping("/channelConfigGet")
    public PlatformResult<ChannelConfigVO> channelConfigGet() {
        DictRes dictRes = dictDomain.dictVOByCode(DictEnum.Key.CHANNEL_CONFIG.getCode());
        if (dictRes == null || StrUtil.isEmpty(dictRes.getValue())) {
            return PlatformResult.success(new ChannelConfigVO());
        }
        return PlatformResult.success(JSONUtil.toBean(dictRes.getValue(), ChannelConfigVO.class));
    }

    /**
     * 对公账户配置查询
     *
     * @return 对公账户配置, 字典未配置时返回全空对象
     */
    @PostMapping("/purseGet")
    public PlatformResult<PurseConfigVO> purseGet() {
        DictRes dictRes = dictDomain.dictVOByCode(DictEnum.Key.PURSE.getCode());
        if (dictRes == null || StrUtil.isEmpty(dictRes.getValue())) {
            return PlatformResult.success(new PurseConfigVO());
        }
        return PlatformResult.success(JSONUtil.toBean(dictRes.getValue(), PurseConfigVO.class));
    }

    /**
     * 对公账户配置修改
     *
     * @param purseConfigVO 对公账户配置
     * @return 空结果
     */
    @PostMapping("/purseSet")
    @FuncPermission("对公账户配置修改")
    public PlatformResult<Void> purseSet(@RequestBody PurseConfigVO purseConfigVO) {
        DictReq dictReq = new DictReq();
        dictReq.setCode(DictEnum.Key.PURSE.getCode());
        dictReq.setValue(JSONUtil.toJsonStr(purseConfigVO));
        dictDomain.dictSave(dictReq);
        return PlatformResult.success();
    }

    /**
     * 平台客服信息查询
     *
     * @return 平台客服信息, 字典未配置时返回全空对象
     */
    @PostMapping("/customerServiceGet")
    public PlatformResult<CustomerServiceConfigVO> customerServiceGet() {
        DictRes dictRes = dictDomain.dictVOByCode(DictEnum.Key.CUSTOMER_SERVICE_CONFIG.getCode());
        if (dictRes == null || StrUtil.isEmpty(dictRes.getValue())) {
            return PlatformResult.success(new CustomerServiceConfigVO());
        }
        return PlatformResult.success(JSONUtil.toBean(dictRes.getValue(), CustomerServiceConfigVO.class));
    }

    /**
     * 平台客服信息修改
     *
     * @param customerServiceConfigVO 平台客服信息
     * @return 空结果
     */
    @PostMapping("/customerServiceSet")
    @FuncPermission("平台客服信息修改")
    public PlatformResult<Void> customerServiceSet(@RequestBody CustomerServiceConfigVO customerServiceConfigVO) {
        DictReq dictReq = new DictReq();
        dictReq.setCode(DictEnum.Key.CUSTOMER_SERVICE_CONFIG.getCode());
        dictReq.setValue(JSONUtil.toJsonStr(customerServiceConfigVO));
        dictDomain.dictSave(dictReq);
        return PlatformResult.success();
    }

    /**
     * CCI分销活动配置查询
     *
     * @return 活动配置 (等级名称/奖项名称默认值 + 提现/转赠/团队展示开关 + 月度分红比例/奖励名称), 字典未配置时返回空配置
     */
    @PostMapping("/cciActivityConfigGet")
    public PlatformResult<CciActivityConfigVO> cciActivityConfigGet() {
        DictRes dictRes = dictDomain.dictVOByCode(DictEnum.Key.CCI_ACTIVITY_CONFIG.getCode());
        if (dictRes == null || StrUtil.isEmpty(dictRes.getValue())) {
            return PlatformResult.success(new CciActivityConfigVO());
        }
        return PlatformResult.success(JSONUtil.toBean(dictRes.getValue(), CciActivityConfigVO.class));
    }

    /**
     * CCI分销活动配置修改
     *
     * @param cciActivityConfigVO 活动配置
     * @return 空结果
     */
    @PostMapping("/cciActivityConfigSet")
    @FuncPermission("CCI分销活动配置修改")
    public PlatformResult<Void> cciActivityConfigSet(@RequestBody CciActivityConfigVO cciActivityConfigVO) {
        DictReq dictReq = new DictReq();
        dictReq.setCode(DictEnum.Key.CCI_ACTIVITY_CONFIG.getCode());
        dictReq.setValue(JSONUtil.toJsonStr(cciActivityConfigVO));
        dictDomain.dictSave(dictReq);
        return PlatformResult.success();
    }

    /**
     * 裂变配置查询
     *
     * @return 裂变配置, 字典未配置时返回默认配置
     */
    @PostMapping("/fissionConfigGet")
    public PlatformResult<FissionConfigVO> fissionConfigGet() {
        DictRes dictRes = dictDomain.dictVOByCode(DictEnum.Key.FISSION_CONFIG.getCode());
        if (dictRes == null || StrUtil.isEmpty(dictRes.getValue())) {
            return PlatformResult.success(FissionConfigVO.defaultConfig());
        }
        try {
            return PlatformResult.success(JSONUtil.toBean(dictRes.getValue(), FissionConfigVO.class));
        } catch (Exception e) {
            log.warn("[sys][config] 裂变配置字典值解析失败, 返回默认配置", e);
            return PlatformResult.success(FissionConfigVO.defaultConfig());
        }
    }

    /**
     * 裂变配置修改
     *
     * @param fissionConfigVO 裂变配置
     * @return 空结果
     */
    @PostMapping("/fissionConfigSet")
    @FuncPermission("裂变配置修改")
    public PlatformResult<Void> fissionConfigSet(@RequestBody FissionConfigVO fissionConfigVO) {
        validateFissionConfig(fissionConfigVO);
        DictReq dictReq = new DictReq();
        dictReq.setCode(DictEnum.Key.FISSION_CONFIG.getCode());
        dictReq.setValue(JSONUtil.toJsonStr(fissionConfigVO));
        dictDomain.dictSave(dictReq);
        return PlatformResult.success();
    }

    /**
     * 校验裂变配置入参
     *
     * @param config 裂变配置
     */
    private void validateFissionConfig(FissionConfigVO config) {
        ThrowsException.isNull(config, BaseErrorCode.PARAM, "裂变配置不能为空");
        List<FissionConfigVO.RoleItem> roles = config.getRoles();
        ThrowsException.isTrue(roles == null || roles.size() != FissionEnum.Role.values().length,
                BaseErrorCode.PARAM, "裂变角色配置必须为" + FissionEnum.Role.values().length + "项");
        Set<Integer> roleCodes = new HashSet<>();
        for (FissionConfigVO.RoleItem role : roles) {
            ThrowsException.isNull(role, BaseErrorCode.PARAM, "裂变角色项不能为空");
            ThrowsException.isNull(role.getRole(), BaseErrorCode.PARAM, "裂变角色编码不能为空");
            ThrowsException.isTrue(FissionEnum.Role.getByCode(role.getRole()) == null,
                    BaseErrorCode.PARAM, "未知裂变角色编码:" + role.getRole());
            ThrowsException.isTrue(!roleCodes.add(role.getRole()), BaseErrorCode.PARAM,
                    "裂变角色编码重复:" + role.getRole());
        }
    }

    /**
     * CCI入账逻辑配置查询
     *
     * @return 配置, 字典未配置时返回空对象
     */
    @PostMapping("/cciIncomeConfigGet")
    public PlatformResult<CciIncomeConfigVO> cciIncomeConfigGet() {
        DictRes dictRes = dictDomain.dictVOByCode(DictEnum.Key.CCI_INCOME_CONFIG.getCode());
        if (dictRes == null || StrUtil.isEmpty(dictRes.getValue())) {
            return PlatformResult.success(new CciIncomeConfigVO());
        }
        try {
            JSONObject raw = JSONUtil.parseObj(dictRes.getValue());
            Object rawPrice = raw.remove("initialUnitPrice");
            CciIncomeConfigVO config = raw.toBean(CciIncomeConfigVO.class);
            config.setInitialUnitPrice(OrderConfigVO.dictValueToMoney(rawPrice));
            return PlatformResult.success(config);
        } catch (Exception e) {
            log.warn("[sys][config] CCI入账逻辑配置字典值解析失败, 返回空配置", e);
            return PlatformResult.success(new CciIncomeConfigVO());
        }
    }

    /**
     * CCI入账逻辑配置修改
     *
     * @param cciIncomeConfigVO 配置
     * @return 空结果
     */
    @PostMapping("/cciIncomeConfigSet")
    @FuncPermission("CCI入账逻辑配置修改")
    public PlatformResult<Void> cciIncomeConfigSet(@RequestBody CciIncomeConfigVO cciIncomeConfigVO) {
        validateCciIncomeConfig(cciIncomeConfigVO);
        JSONObject raw = JSONUtil.parseObj(cciIncomeConfigVO);
        raw.set("initialUnitPrice", cciIncomeConfigVO.getInitialUnitPrice().getCent());
        DictReq dictReq = new DictReq();
        dictReq.setCode(DictEnum.Key.CCI_INCOME_CONFIG.getCode());
        dictReq.setValue(JSONUtil.toJsonStr(raw));
        dictDomain.dictSave(dictReq);
        return PlatformResult.success();
    }

    /**
     * 校验 CCI入账逻辑配置入参
     *
     * @param config 配置
     */
    private void validateCciIncomeConfig(CciIncomeConfigVO config) {
        ThrowsException.isNull(config, BaseErrorCode.PARAM, "CCI入账逻辑配置不能为空");
        ThrowsException.isNull(config.getInitialUnitPrice(), BaseErrorCode.PARAM, "初始单价不能为空");
        ThrowsException.isTrue(config.getInitialUnitPrice().getCent() < 0, BaseErrorCode.PARAM,
                "初始单价不能小于0");
        validatePositivePercent(config.getUserArrivalRatio(), "用户到账比例");
        validatePercent(config.getCapitalEntryRatio(), "资金入账比例");
        validatePositivePercent(config.getVirtualCapitalEntryRatio(), "虚拟资金入账比例");
        validatePercent(config.getWithdrawFeeRatio(), "提现手续费比例");
        validatePercent(config.getWithdrawCapitalPoolRatio(), "提现进入资金池比例");
        validatePercent(config.getWithdrawVirtualPoolRatio(), "提现进入虚拟池比例");
    }

    /**
     * 校验必须大于 0 的百分数 (0, 100]
     *
     * @param ratio 比例
     * @param fieldName 字段名称
     */
    private void validatePositivePercent(BigDecimal ratio, String fieldName) {
        validatePercent(ratio, fieldName);
        ThrowsException.isTrue(ratio.signum() <= 0, BaseErrorCode.PARAM, fieldName + "必须大于0");
    }

    /**
     * 校验 0-100 百分数
     *
     * @param ratio 比例
     * @param fieldName 字段名称
     */
    private void validatePercent(BigDecimal ratio, String fieldName) {
        ThrowsException.isNull(ratio, BaseErrorCode.PARAM, fieldName + "不能为空");
        ThrowsException.isTrue(ratio.compareTo(BigDecimal.ZERO) < 0 || ratio.compareTo(MAX_PERCENT) > 0,
                BaseErrorCode.PARAM, fieldName + "需在0-100之间");
    }
}
