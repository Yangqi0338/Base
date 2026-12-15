package com.newzkl.platform.base.biz.finance.domain.account.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.ConfigChannelRepository;
import com.newzkl.platform.base.biz.finance.model.account.req.BatchQueryConfigChannelQuery;
import com.newzkl.platform.base.biz.finance.model.account.res.BatchQueryConfigChannelRes;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigChannelVO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ServiceFeeConfigVO;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.facade.AmountRateDTO;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import com.newzkl.platform.base.common.ddd.model.auth.TenantChannelPolicy;
import org.springframework.beans.factory.annotation.Autowired;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

/**
 * @author niu
 * @description:
 * @date 2024/4/3 10:13
 */
@Service
@RequiredArgsConstructor
public class AccountPurseConfigDomainImpl implements AccountPurseConfigDomain {

    private final AccountPurseConfigRepository accountPurseConfigRepository;

    private final ConfigChannelRepository channelConfigRepository;

    @Autowired(required = false)
    private TenantChannelPolicy tenantChannelPolicy = channelId -> false;

    @Override
    public void saveChannelChargeConfig(ChargeConfigChannelReq req) {
        channelConfigRepository.saveChannelConfig(buildChannelConfig(req));
    }

    /**
     * 修改渠道商服务费与选品范围
     *
     * <p>费率写 {@code platformConfig/operatorConfig} 阶梯列, 选品范围写 {@code pallet_scope} 列:
     * 二者同属一条 {@code config_channel} 配置行, 共用本入口。</p>
     *
     * 未填写范围时保留原值，新建配置按渠道身份设置默认值。
     *
     * @param channelId           渠道商账号ID
     * @param serviceFeeConfigVO  服务费配置(含阶梯 {@code itemList} 与选品范围 {@code palletScope})
     */
    @Override
    public void serviceFeeConfigEdit(Long channelId, ServiceFeeConfigVO serviceFeeConfigVO) {
        TreeMap<Integer, Double> platformConfig = new TreeMap<>();
        for (AmountRateDTO item : serviceFeeConfigVO.getItemList()) {
            platformConfig.put(item.getAmount(), item.getRate());
        }
        ChargeConfigChannelReq req = new ChargeConfigChannelReq();
        req.setChannelId(channelId);
        req.setPlatformConfig(platformConfig);
        req.setPalletScope(serviceFeeConfigVO.getPalletScope());
        saveChannelChargeConfig(req);
    }

    /**
     * 查询渠道商服务费与选品范围
     *
     * 缺省时内部渠道回显全平台，租户渠道回显专属市场。
     *
     * @param channelId 渠道商账号ID
     * @return 服务费配置(含选品范围, 恒非 null)
     */
    @Override
    public ServiceFeeConfigVO queryServiceFeeConfig(Long channelId) {
        ServiceFeeConfigVO serviceFeeConfigVO = new ServiceFeeConfigVO();
        serviceFeeConfigVO.setItemList(new ArrayList<>());
        serviceFeeConfigVO.setPalletScope(tenantChannelPolicy.isTenantChannel(channelId)
                ? ChannelEnum.PalletScope.BIND_EXCLUSIVE_MARKET : ChannelEnum.PalletScope.ALL_PLATFORM);
        ConfigChannelVO channelConfigVO = channelConfigRepository.queryChannelConfig(channelId);
        if (channelConfigVO == null) {
            // 渠道商尚未配置过服务费, 兜底返回空配置
            return serviceFeeConfigVO;
        }
        String platformConfig = channelConfigVO.getPlatformConfig();
        if (StrUtil.isNotBlank(platformConfig)) {
            Map<String, Number> configMap = JSONUtil.parseObj(platformConfig).toBean(Map.class);
            List<AmountRateDTO> itemList = new ArrayList<>();
            configMap.forEach((amount, rate) -> {
                AmountRateDTO item = new AmountRateDTO();
                item.setAmount(NumberUtil.parseInt(amount));
                item.setRate(NumberUtil.toDouble(rate));
                itemList.add(item);
            });
            serviceFeeConfigVO.setItemList(itemList);
        }
        serviceFeeConfigVO.setServiceFee(channelConfigVO.getPlatformNowValue());
        if (channelConfigVO.getPalletScope() != null) {
            serviceFeeConfigVO.setPalletScope(channelConfigVO.getPalletScope());
        }
        return serviceFeeConfigVO;
    }

    @Override
    public void alterChannelNowChargeConfig(Long channelId, Integer rechargeAmount) {
        // 获取渠道商配置
        ConfigChannelVO channelConfigVO = channelConfigRepository.queryChannelConfig(channelId);
        if (channelConfigVO == null) {
            return;
        }
        TreeMap<String, Object> platformConfig = JSONUtil.toBean(channelConfigVO.getPlatformConfig(), TreeMap.class);
        HashMap<Integer, Object> operatorConfig = JSONUtil.toBean(channelConfigVO.getOperatorConfig(), HashMap.class);
        assert platformConfig != null;
        assert operatorConfig != null;
        // treeMap key自然排序，降序后遍历，取首次对比匹配的值
        for (Map.Entry<String, Object> entry : platformConfig.descendingMap().entrySet()) {
            Integer key = NumberUtil.parseInt(entry.getKey());

            if (key >= rechargeAmount) {
                channelConfigVO.setPlatformNowValue(NumberUtil.toBigDecimal(StrUtil.toString(entry.getValue())).doubleValue());
                channelConfigVO.setOperatorNowValue(NumberUtil.toBigDecimal(MapUtil.get(operatorConfig, key, String.class, "0")).doubleValue());
                channelConfigVO.setAlterTime(LocalDateTime.now());
                // 更新服务费配置
                channelConfigRepository.alterChannelConfigNowValue(channelConfigVO);
                break;
            }
        }
    }

    @Override
    public ConfigChannelVO queryChannelConfig(Long channelId) {
        return channelConfigRepository.queryChannelConfig(channelId);
    }

    @Override
    public List<ConfigChannelVO> queryChannelConfigs(List<Long> channelIds) {
        return channelConfigRepository.queryChannelConfigs(channelIds);
    }

    @Override
    public List<BatchQueryConfigChannelRes> batchQueryChannelConfig(BatchQueryConfigChannelQuery req) {
        return channelConfigRepository.batchQueryChannelConfig(req);
    }

    @Override
    public ConfigSupplierVO querySupplierConfig() {
        return accountPurseConfigRepository.querySupplierConfig();
    }

    /**
     * 保存供应商配置
     *
     * <p>算力兑换比例与供应商字段同存一份配置: 比例必填且限定 1~1000000 的正整数,
     * 0/负数会反向动账, 超大比例放大单笔算力入账的溢出与错价风险</p>
     *
     * @param configSupplierVO 供应商配置
     */
    @Override
    public void saveSupplierConfig(ConfigSupplierVO configSupplierVO) {
        Integer ratio = configSupplierVO == null ? null : configSupplierVO.getRatio();
        ThrowsException.isTrue(ratio == null, BaseErrorCode.PARAM, "算力兑换比例不能为空");
        ThrowsException.isTrue(ratio <= 0 || ratio > 1_000_000, BaseErrorCode.PARAM, "算力兑换比例必须为 1~1000000 的正整数");
        accountPurseConfigRepository.saveSupplierConfig(configSupplierVO);
    }

    @Override
    public ChannelConfigVO defaultChannelConfig() {
        return accountPurseConfigRepository.defaultChannelConfig();
    }

    /**
     * 获取算力充值所需的兑换比例
     *
     * <p>比例缺失属于平台配置事故, 静默兜底默认比例会造成错价与资损, 因此直接拒绝充值</p>
     *
     * @return 兑换比例 (1 分 = N 算力)
     */
    @Override
    public int requireRatio() {
        Integer ratio = querySupplierConfig().getRatio();
        ThrowsException.isTrue(ratio == null, FinanceErrorCode.COMPUTING_RATIO_NOT_CONFIGURED);
        return ratio;
    }

    /**
     * 将充值金额换算为算力整值
     *
     * <p>分值 × 比例的纯整数乘法: 乘积恒为整数无需取整; 溢出由
     * {@code multiplyExact} 显式抛出, 避免静默环绕产生错账</p>
     *
     * @param money 充值金额 (元)
     * @return 算力整值
     */
    @Override
    public long convertToComputing(Money money) {
        return Math.multiplyExact(money.getCent(), requireRatio());
    }

    /**
     * 由充值/服务费入参组装配置 VO
     *
     * <p>{@code palletScope} 原样透传(可为 null): null 表示本次不改选品范围,
     * 由仓储层按"空值不覆盖"落库, 避免改费率时把选品范围冲掉。</p>
     *
     * @param req 渠道商配置入参
     * @return 渠道商配置VO
     */
    private ConfigChannelVO buildChannelConfig(ChargeConfigChannelReq req) {
        ConfigChannelVO channelConfigVO = new ConfigChannelVO();
        channelConfigVO.setChannelId(req.getChannelId());
        if (req.getPlatformConfig() != null) {
            channelConfigVO.setPlatformConfig(JSONUtil.toJsonStr(req.getPlatformConfig()));
            channelConfigVO.setOperatorConfig(JSONUtil.toJsonStr(req.getPlatformConfig()));
        }
        if (CollectionUtil.isNotEmpty(req.getPlatformConfig())) {
            channelConfigVO.setPlatformNowValue(req.getPlatformConfig().firstEntry().getValue());
        }
        if (CollectionUtil.isNotEmpty(req.getPlatformConfig())) {
            channelConfigVO.setOperatorNowValue(req.getPlatformConfig().firstEntry().getValue());
        }
        channelConfigVO.setPalletScope(req.getPalletScope());
        channelConfigVO.setAlterTime(LocalDateTime.now());
        return channelConfigVO;
    }
}
