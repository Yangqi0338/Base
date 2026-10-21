package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.domain.adapt.api.DictApi;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.sys.facade.IDictFacade;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcQuery;
import com.newzkl.platform.base.biz.sys.facade.model.DictRpcReq;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.sys.DictEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@code DictApi} 的跨域实现
 *
 * <p>经 {@link IDictFacade} 调 biz-sys 字典能力。</p>
 *
 * <p>字典值为 JSON 字符串, 反序列化 / null 兜底由调用方仓储负责
 * (见 {@code AccountPurseConfigRepositoryImpl}/{@code WithdrawRepositoryImpl})。</p>
 *
 * @author KC
 */
@Slf4j
@Component("financeDictApi")
public class DictApiImpl implements DictApi {

    @RpcReference
    private IDictFacade dictFacade;

    @Override
    public ConfigSupplierVO querySupplierConfig() {
        String value = dictFacade.get(DictRpcQuery.of(DictEnum.Key.SUPPLIER_CONFIG.getCode()));
        ConfigSupplierVO configSupplierVO = JSONUtil.toBean(value, ConfigSupplierVO.class);
        if (configSupplierVO == null) {
            configSupplierVO = new ConfigSupplierVO();
            configSupplierVO.setSkuSpaceFee(0);
            configSupplierVO.setDepositSettleSub(0);
            configSupplierVO.setWithdrawRate(5);
            configSupplierVO.setPurchaseMinimumNum(1);
        }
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
     * <p>字典值缺失 / JSON 非法时返回全默认对象; 旧字典行没有 {@code rechargeMinAmount}/
     * {@code rechargeMaxAmount} 两键时分别回填默认 1 / 100000 元 —— 充值入口据此做单笔上下限校验,
     * 不能让 null 流到比较处 (拆箱 NPE 或误判为 0)。</p>
     *
     * @return 订单配置, 恒非 null
     */
    @Override
    public OrderConfigVO queryOrderConfig() {
        OrderConfigVO orderConfig = null;
        try {
            String value = dictFacade.get(DictRpcQuery.of(DictEnum.Key.ORDER_CONFIG.getCode()));
            orderConfig = JSONUtil.toBean(value, OrderConfigVO.class);
        } catch (Exception e) {
            // 字典值损坏不能把充值入口整个打挂: 记日志后按默认上下限继续
            log.error("[finance][dict] 订单配置解析失败, 充值上下限回退默认值", e);
        }
        if (orderConfig == null) {
            orderConfig = new OrderConfigVO();
        }
        // 旧字典行没有 rechargeMinAmount/rechargeMaxAmount 两键时回填默认 1 / 100000 元
        orderConfig.setRechargeMinAmount(orderConfig.rechargeMinAmountOrDefault());
        orderConfig.setRechargeMaxAmount(orderConfig.rechargeMaxAmountOrDefault());
        return orderConfig;
    }

}
