package com.newzkl.platform.base.biz.finance.domain.account.service;

import com.newzkl.platform.base.biz.finance.model.account.req.BatchQueryConfigChannelQuery;
import com.newzkl.platform.base.common.ddd.facade.ChargeConfigChannelReq;
import com.newzkl.platform.base.biz.finance.model.account.res.BatchQueryConfigChannelRes;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigChannelVO;
import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.biz.finance.model.account.vo.ServiceFeeConfigVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;

import java.util.List;

/**
 * @author niu
 * @description: 客户账户配置
 * @date 2024/4/3 10:08
 */
public interface AccountPurseConfigDomain {



    /**
     * 保存渠道商服务费配置
     *
     * @param req
     */
    void saveChannelChargeConfig(ChargeConfigChannelReq req);

    /**
     * 渠道商服务费修改
     *
     * <p>把阶梯配置项列表折叠成金额升序的 {@code TreeMap} 后落库。</p>
     *
     * @param channelId          渠道商账号ID
     * @param serviceFeeConfigVO 服务费配置
     */
    void serviceFeeConfigEdit(Long channelId, ServiceFeeConfigVO serviceFeeConfigVO);

    /**
     * 查询渠道商服务费
     *
     * <p>渠道商尚无配置记录时返回阶梯项为空列表的对象, 不抛异常</p>
     *
     * @param channelId 渠道商账号ID
     * @return 服务费配置
     */
    ServiceFeeConfigVO queryServiceFeeConfig(Long channelId);

    /**
     * 更新渠道商当前服务费配置
     *
     * @param channelId      渠道商id
     * @param rechargeAmount 充值金额
     */
    void alterChannelNowChargeConfig(Long channelId, Integer rechargeAmount);

    /**
     * 查询渠道商服务费配置
     *
     * @param channelId
     * @return
     */
    ConfigChannelVO queryChannelConfig(Long channelId);

    /**
     * 查询渠道商配置
     *
     * @param channelIds
     * @return
     */
    List<ConfigChannelVO> queryChannelConfigs(List<Long> channelIds);

    /**
     * 批量查询渠道商服务费配置
     *
     * @param req
     * @return
     */
    List<BatchQueryConfigChannelRes> batchQueryChannelConfig(BatchQueryConfigChannelQuery req);

    /**
     * 查询供应商配置 (含算力兑换比例)
     *
     * <p>字典未配置或值损坏时返回默认字段, 比例为空, 不抛异常</p>
     *
     * @return 供应商配置, 恒非 null
     */
    ConfigSupplierVO querySupplierConfig();

    /**
     * 保存供应商配置 (整体覆盖写, 含算力兑换比例)
     *
     * <p>算力兑换比例必填且为 1~1000000 的正整数</p>
     *
     * @param configSupplierVO 供应商配置
     */
    void saveSupplierConfig(ConfigSupplierVO configSupplierVO);

    /**
     * 查询全局数智门店配置
     *
     * <p>取字典 {@code DictEnum.Key.CHANNEL_CONFIG}, 字典缺省时返回金额阈值全 0 的兜底对象, 永不为 null。</p>
     *
     * @return 数智门店配置
     */
    ChannelConfigVO defaultChannelConfig();

    /**
     * 获取算力充值所需的兑换比例
     *
     * <p>算力充值链路唯一读取入口: 从供应商配置取比例, 未配置 / 非法时直接抛业务异常拒绝充值,
     * 不允许调用方自行兜底默认比例</p>
     *
     * @return 兑换比例 (1 分 = N 算力), 恒为正整数
     */
    int requireRatio();

    /**
     * 将充值金额换算为算力整值
     *
     * <p>算力换算唯一收敛入口 (营销金兑换与三方回调共用): 分值 × 比例, 乘积恒为整数不取整;
     * 乘法采用安全整数运算, 溢出时显式失败, 不落半笔账</p>
     *
     * @param money 充值金额 (元)
     * @return 算力整值
     */
    long convertToComputing(Money money);
}
