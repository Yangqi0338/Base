package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.biz.finance.model.purse.vo.ComputingConfigVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;

/**
 * 字典域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface DictApi {

    ConfigSupplierVO querySupplierConfig();

    /**
     * 保存供应商配置
     *
     * @param configSupplierVO 供应商配置
     */
    void saveSupplierConfig(ConfigSupplierVO configSupplierVO);

    /**
     * 查询全局供应商配置
     */
    ChannelConfigVO defaultChannelConfig();

    /**
     * 查询订单配置 ({@code DictEnum.Key.ORDER_CONFIG}, 字典码 1002)
     *
     * <p>充值单笔上下限 {@code rechargeMinAmount}/{@code rechargeMaxAmount} 取自本配置。
     * 字典未配置或缺这两个键时, 由实现回填默认值 (1 / 100000 元), 调用方无需判空。</p>
     *
     * @return 订单配置, 恒非 null
     */
    OrderConfigVO queryOrderConfig();

    /**
     * 查询算力账户配置 ({@code DictEnum.Key.COMPUTING_CONFIG}, 字典码 1012)
     *
     * <p>未配置或字典值损坏时返回 {@code ratio} 为 null 的对象, 不内置默认比例;
     * 是否需要默认值由领域层决定</p>
     *
     * @return 算力账户配置, 恒非 null
     */
    ComputingConfigVO queryComputingConfig();

    /**
     * 保存算力账户配置 (整体覆盖写)
     *
     * @param config 算力账户配置
     */
    void saveComputingConfig(ComputingConfigVO config);
}
