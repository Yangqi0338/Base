package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.finance.model.account.vo.ConfigSupplierVO;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;

/**
 * 字典域跨服务出站端口 (outbound port)
 *
 * <p>迁移: 原直连 {@code com.zkl.scm.user.rpc.facade.IDictFacade};
 * 中台化后跨域只经端口, 由入口 starter 侧远程 consumer 覆盖默认实现。</p>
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
     * 字典未配置或旧字典缺这两个键时, 由实现回填默认值 (1 / 100000 元), 调用方无需判空。</p>
     *
     * @return 订单配置, 恒非 null
     */
    OrderConfigVO queryOrderConfig();
}
