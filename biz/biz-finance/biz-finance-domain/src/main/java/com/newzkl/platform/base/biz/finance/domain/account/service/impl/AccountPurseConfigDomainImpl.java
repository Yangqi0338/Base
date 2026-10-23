package com.newzkl.platform.base.biz.finance.domain.account.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.AccountPurseConfigRepository;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.ConfigChannelRepository;
import com.newzkl.platform.base.biz.finance.domain.account.service.AccountPurseConfigDomain;
import com.newzkl.platform.base.biz.finance.model.account.req.BatchQueryConfigChannelQuery;
import com.newzkl.platform.base.common.ddd.facade.AmountRateDTO;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.biz.finance.model.account.res.BatchQueryConfigChannelRes;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigChannelVO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ServiceFeeConfigVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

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
     * <p>选品范围空值口径: 入参 {@code palletScope} 为 null 时<b>不覆盖</b>库内已有值
     * (新增行时落库表默认 {@code ALL_PLATFORM} = 1); 默认值口径统一为
     * {@link ChannelEnum.PalletScope#ALL_PLATFORM}, 与 DDL 默认值、读链兜底一致。</p>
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
        // 选品范围透传: 原实现只读 itemList, palletScope 在领域层被丢弃导致配置永远存不进去
        req.setPalletScope(serviceFeeConfigVO.getPalletScope());
        saveChannelChargeConfig(req);
    }

    /**
     * 查询渠道商服务费与选品范围
     *
     * <p>回显口径: {@code palletScope} 取库内真值; 配置行不存在或该列历史为空时回填
     * {@link ChannelEnum.PalletScope#ALL_PLATFORM}(1), 与写链默认值、读链兜底一致,
     * 前端据此显示真实范围(前端自身 {@code ?? 2} 兜底不再生效)。</p>
     *
     * @param channelId 渠道商账号ID
     * @return 服务费配置(含选品范围, 恒非 null)
     */
    @Override
    public ServiceFeeConfigVO queryServiceFeeConfig(Long channelId) {
        ServiceFeeConfigVO serviceFeeConfigVO = new ServiceFeeConfigVO();
        serviceFeeConfigVO.setItemList(new ArrayList<>());
        serviceFeeConfigVO.setPalletScope(ChannelEnum.PalletScope.ALL_PLATFORM);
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
     * @param configSupplierVO 供应商配置
     */
    @Override
    public void saveSupplierConfig(ConfigSupplierVO configSupplierVO) {
        accountPurseConfigRepository.saveSupplierConfig(configSupplierVO);
    }

    @Override
    public ChannelConfigVO defaultChannelConfig() {
        return accountPurseConfigRepository.defaultChannelConfig();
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
        channelConfigVO.setPlatformConfig(JSONUtil.toJsonStr(req.getPlatformConfig()));
        channelConfigVO.setOperatorConfig(JSONUtil.toJsonStr(req.getPlatformConfig()));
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
