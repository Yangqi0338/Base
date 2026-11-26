package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;

/**
 * 字典域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface DictApi {

    /**
     * 查询供应商配置 ({@code DictEnum.Key.SUPPLIER_CONFIG}, 字典码 1004)
     *
     * <p>字典值含供应商字段与算力兑换比例 {@code ratio}; 未配置或 JSON 非法时返回默认对象,
     * {@code ratio} 保持 null</p>
     *
     * @return 供应商配置, 恒非 null
     */
    ConfigSupplierVO querySupplierConfig();

    /**
     * 保存供应商配置 (整体覆盖写字典 1004)
     *
     * @param configSupplierVO 供应商配置, 含算力兑换比例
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
     * 查询 CCI 分销活动配置 ({@code DictEnum.Key.CCI_ACTIVITY_CONFIG}, 字典码 1015)
     *
     * <p>字典值含等级名称默认值与 C 端提现/转赠/团队展示开关; 字典未配置或 JSON 非法时
     * 返回空配置对象, 开关保持 null 由调用方按未开放处理</p>
     *
     * @return 活动配置, 恒非 null
     */
    CciActivityConfigVO queryCciActivityConfig();
}
