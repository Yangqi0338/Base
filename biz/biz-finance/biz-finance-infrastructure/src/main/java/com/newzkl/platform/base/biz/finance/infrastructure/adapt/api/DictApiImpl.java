package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
import com.newzkl.platform.base.common.ddd.facade.CciIncomeConfigVO;
import com.newzkl.platform.base.common.ddd.facade.FissionConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import com.newzkl.platform.base.common.ddd.model.properties.AppMarketProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@code DictApi} 的跨域实现
 *
 * <p>经 {@link IDictFacade} 调 biz-sys 字典能力。</p>
 *
 * <p>字典值为 JSON 字符串: 供应商配置与订单配置在此完成反序列化与缺省兜底,
 * 其余配置由调用方按业务口径处理</p>
 *
 * @author KC
 */
@Slf4j
@Component("financeDictApi")
public class DictApiImpl implements DictApi {

    @RpcReference
    private IDictFacade dictFacade;

    /**
     * 查询供应商配置
     *
     * <p>字典 {@code SUPPLIER_CONFIG} (1004) 的 JSON 结构含供应商字段与算力兑换比例; 未配置 /
     * JSON 非法时返回默认对象, {@code ratio} 保持 null, 由充值链路决定拒绝充值</p>
     *
     * @return 供应商配置, 恒非 null
     */
    @Override
    public ConfigSupplierVO querySupplierConfig() {
        String value = dictFacade.get(DictRpcQuery.of(DictEnum.Key.SUPPLIER_CONFIG.getCode()));
        try {
            if (StrUtil.isNotBlank(value)) {
                ConfigSupplierVO configSupplierVO = JSONUtil.toBean(value, ConfigSupplierVO.class);
                if (configSupplierVO != null) {
                    return configSupplierVO;
                }
            }
        } catch (Exception e) {
            // 字典值损坏不能把配置读取与充值入口打挂: 记日志后按未配置处理, 比例缺失时由领域层拒绝充值
            log.error("[finance][dict] 供应商配置解析失败, 按未配置处理", e);
        }
        ConfigSupplierVO configSupplierVO = new ConfigSupplierVO();
        configSupplierVO.setSkuSpaceFee(0);
        configSupplierVO.setDepositSettleSub(0);
        configSupplierVO.setWithdrawRate(5);
        configSupplierVO.setPurchaseMinimumNum(1);
        return configSupplierVO;
    }

    @Override
    public void saveSupplierConfig(ConfigSupplierVO configSupplierVO) {
        dictFacade.set(DictRpcReq.of(DictEnum.Key.SUPPLIER_CONFIG.getCode(), JSONUtil.toJsonStr(configSupplierVO)));
    }

    @Override
    public ChannelConfigVO defaultChannelConfig() {
        String value = dictFacade.get(DictRpcQuery.of(DictEnum.Key.CHANNEL_CONFIG.getCode()));
        ChannelConfigVO channelConfigVO = JSONUtil.toBean(value, ChannelConfigVO.class);
        if (channelConfigVO == null) {
            // 字典未配置时给出 0 兜底: 调用方对金额阈值做拆箱比较, null 会直接 NPE
            channelConfigVO = new ChannelConfigVO();
            channelConfigVO.setMinimumRechargeAmount(Money.ZERO);
            channelConfigVO.setMinimumWithdrawalAmount(Money.ZERO);
            channelConfigVO.setMaximumDailyWithdrawalAmount(Money.ZERO);
            channelConfigVO.setWithdrawalFee(0L);
        }
        return channelConfigVO;
    }

    /**
     * 查询订单配置
     *
     * <p>字典值缺失 / JSON 非法时返回全默认对象; 字典行没有 {@code rechargeMinAmount}/
     * {@code rechargeMaxAmount} 两键时分别回填默认 100 分 (1 元) / 10000000 分 (100000 元) ——
     * 充值入口据此做单笔上下限校验, 不能让 null 流到比较处。</p>
     *
     * <p><b>充值上下限单位: 分</b>。字典 JSON 数字按分解释 (100 = 1 元); 兼容旧写入方
     * (如管理端经 Money 序列化) 产生的元字符串, 含小数点按元、纯整数按分。</p>
     *
     * @return 订单配置, 恒非 null
     */
    @Override
    public OrderConfigVO queryOrderConfig() {
        OrderConfigVO orderConfig = new OrderConfigVO();
        try {
            String value = dictFacade.get(DictRpcQuery.of(DictEnum.Key.ORDER_CONFIG.getCode()));
            if (StrUtil.isNotBlank(value)) {
                JSONObject json = JSONUtil.parseObj(value);
                orderConfig = json.toBean(OrderConfigVO.class);
                // Money 字段按「分」口径重新解析 (HuTool toBean 对数字按元处理, 与字典口径不符);
                // 与管理端配置页回环共用 OrderConfigVO 的统一转换
                orderConfig.setRechargeMinAmount(OrderConfigVO.dictValueToMoney(json.get("rechargeMinAmount")));
                orderConfig.setRechargeMaxAmount(OrderConfigVO.dictValueToMoney(json.get("rechargeMaxAmount")));
            }
        } catch (Exception e) {
            // 字典值损坏不能把充值入口整个打挂: 记日志后按默认上下限继续
            log.error("[finance][dict] 订单配置解析失败, 充值上下限回退默认值", e);
            orderConfig = new OrderConfigVO();
        }
        // 旧字典行缺 rechargeMinAmount/rechargeMaxAmount 两键时回填默认值
        orderConfig.setRechargeMinAmount(orderConfig.rechargeMinAmountOrDefault());
        orderConfig.setRechargeMaxAmount(orderConfig.rechargeMaxAmountOrDefault());
        return orderConfig;
    }

    /**
     * 查询一期 CCI 分销活动配置
     *
     * <p>字典值缺失 / JSON 非法时返回空配置对象, 不抛异常 —— 提现/转赠开关按未开放处理,
     * 不能让字典损坏把钱包动账入口打挂</p>
     *
     * @return 活动配置, 恒非 null
     */
    private CciActivityConfigVO queryCciActivityConfig() {
        try {
            String value = dictFacade.get(DictRpcQuery.of(DictEnum.Key.CCI_ACTIVITY_CONFIG.getCode()));
            if (StrUtil.isNotBlank(value)) {
                return JSONUtil.toBean(value, CciActivityConfigVO.class);
            }
        } catch (Exception e) {
            log.error("[finance][dict] CCI分销活动配置解析失败, 按未配置处理", e);
        }
        return new CciActivityConfigVO();
    }

    @Override
    public CciActivityConfigVO.WithdrawSettings currentWithdrawSettings() {
        if (AppMarketProperties.isPhase2()) {
            return toWithdrawSettings(queryFissionConfig().getWithdrawSettings());
        }
        CciActivityConfigVO.WithdrawSettings settings = queryCciActivityConfig().getWithdrawSettings();
        return settings == null ? new CciActivityConfigVO.WithdrawSettings() : settings;
    }

    @Override
    public CciActivityConfigVO.TransferSettings currentTransferSettings() {
        if (AppMarketProperties.isPhase2()) {
            return toTransferSettings(queryFissionConfig().getTransferSettings());
        }
        CciActivityConfigVO.TransferSettings settings = queryCciActivityConfig().getTransferSettings();
        return settings == null ? new CciActivityConfigVO.TransferSettings() : settings;
    }

    /**
     * 查询 CCI 币提现到金豆入口开关
     *
     * <p>仅二期读取裂变配置 1016 的 {@code cciCoinWithdraw}; 一期恒 false,
     * 不回退一期 CCI 提现开关, 配置缺失或损坏按未开放处理</p>
     *
     * @return true 表示入口开放
     */
    @Override
    public boolean cciCoinWithdrawEnabled() {
        if (!AppMarketProperties.isPhase2()) {
            return false;
        }
        FissionConfigVO.WithdrawSettings settings = queryFissionConfig().getWithdrawSettings();
        return settings != null && Boolean.TRUE.equals(settings.getCciCoinWithdraw());
    }

    /**
     * 查询裂变配置
     *
     * <p>字典值缺失或 JSON 非法时返回空配置对象, 开关保持 null 由调用方按未开放处理</p>
     *
     * @return 裂变配置, 恒非 null
     */
    private FissionConfigVO queryFissionConfig() {
        try {
            String value = dictFacade.get(DictRpcQuery.of(DictEnum.Key.FISSION_CONFIG.getCode()));
            if (StrUtil.isNotBlank(value)) {
                FissionConfigVO config = JSONUtil.toBean(value, FissionConfigVO.class);
                if (config != null) {
                    return config;
                }
            }
        } catch (Exception e) {
            log.error("[finance][dict] 裂变配置解析失败, 按未配置处理", e);
        }
        return new FissionConfigVO();
    }

    /**
     * 查询 CCI 入账逻辑配置
     *
     * <p>字典 {@code CCI_INCOME_CONFIG} (1017) 的 JSON 结构; 初始单价字典存分,
     * 解析后回转 Money; 未配置或 JSON 非法时返回空配置对象</p>
     *
     * @return CCI 入账逻辑配置, 恒非 null
     */
    @Override
    public CciIncomeConfigVO queryCciIncomeConfig() {
        try {
            String value = dictFacade.get(DictRpcQuery.of(DictEnum.Key.CCI_INCOME_CONFIG.getCode()));
            if (StrUtil.isBlank(value)) {
                return new CciIncomeConfigVO();
            }
            JSONObject raw = JSONUtil.parseObj(value);
            Object rawPrice = raw.remove("initialUnitPrice");
            CciIncomeConfigVO config = raw.toBean(CciIncomeConfigVO.class);
            if (config == null) {
                return new CciIncomeConfigVO();
            }
            config.setInitialUnitPrice(OrderConfigVO.dictValueToMoney(rawPrice));
            return config;
        } catch (Exception e) {
            // 配置损坏不能阻断换算调用方判断: 记日志后按未配置处理, 由调用方显式拒绝
            log.error("[finance][dict] CCI入账逻辑配置解析失败, 按未配置处理", e);
            return new CciIncomeConfigVO();
        }
    }

    /**
     * 裂变提现开关转生效开关结构
     *
     * @param source 裂变配置提现开关, 可空
     * @return 生效提现开关, 恒非 null
     */
    private CciActivityConfigVO.WithdrawSettings toWithdrawSettings(FissionConfigVO.WithdrawSettings source) {
        CciActivityConfigVO.WithdrawSettings settings = new CciActivityConfigVO.WithdrawSettings();
        if (source != null) {
            settings.setBalanceWithdraw(source.getBalanceWithdraw());
            settings.setCciWithdraw(source.getCciWithdraw());
        }
        return settings;
    }

    /**
     * 裂变转赠开关转生效开关结构
     *
     * @param source 裂变配置转赠开关, 可空
     * @return 生效转赠开关, 恒非 null
     */
    private CciActivityConfigVO.TransferSettings toTransferSettings(FissionConfigVO.TransferSettings source) {
        CciActivityConfigVO.TransferSettings settings = new CciActivityConfigVO.TransferSettings();
        if (source != null) {
            settings.setBalanceTransfer(source.getBalanceTransfer());
            settings.setCciTransfer(source.getCciTransfer());
        }
        return settings;
    }

}
