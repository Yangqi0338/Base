package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.CciActivityConfigVO;
import com.newzkl.platform.base.common.ddd.facade.CciIncomeConfigVO;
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
     * 查询当前生效的提现开关
     *
     * <p>按 Nacos 阶段开关选择配置来源: 一期读 {@code CCI_ACTIVITY_CONFIG} (1015),
     * 二期读 {@code FISSION_CONFIG} (1016); 二期配置缺失或损坏时返回空开关,
     * 调用方按未开放处理, 不回退一期</p>
     *
     * @return 提现开关, 恒非 null
     */
    CciActivityConfigVO.WithdrawSettings currentWithdrawSettings();

    /**
     * 查询当前生效的转赠开关
     *
     * <p>按 Nacos 阶段开关选择配置来源: 一期读 {@code CCI_ACTIVITY_CONFIG} (1015),
     * 二期读 {@code FISSION_CONFIG} (1016); 二期配置缺失或损坏时返回空开关,
     * 调用方按未开放处理, 不回退一期</p>
     *
     * @return 转赠开关, 恒非 null
     */
    CciActivityConfigVO.TransferSettings currentTransferSettings();

    /**
     * 查询 CCI 币提现到金豆入口开关
     *
     * <p>仅二期生效: 读 {@code FISSION_CONFIG} (1016) 的 {@code withdrawSettings.cciCoinWithdraw},
     * 未配置/损坏/字段非 true 均按未开放处理; 一期恒 false, 不回退一期 CCI 提现开关</p>
     *
     * @return true 表示入口开放
     */
    boolean cciCoinWithdrawEnabled();

    /**
     * 查询 CCI 入账逻辑配置 ({@code DictEnum.Key.CCI_INCOME_CONFIG}, 字典码 1017)
     *
     * <p>字典 JSON 中初始单价按分存储, 实现回转为 Money; 未配置或 JSON 非法时
     * 返回空配置对象 (各字段 null), 调用方按未配置拒绝换算</p>
     *
     * @return CCI 入账逻辑配置, 恒非 null
     */
    CciIncomeConfigVO queryCciIncomeConfig();
}
