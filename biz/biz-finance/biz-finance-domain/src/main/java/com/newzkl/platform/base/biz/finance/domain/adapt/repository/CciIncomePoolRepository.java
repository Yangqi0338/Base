package com.newzkl.platform.base.biz.finance.domain.adapt.repository;

import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolDTO;

/**
 * CCI 资金池仓储
 *
 * <p>全局单行, 换算串行化依赖加锁读取与事务内回写</p>
 *
 * @author noah
 */
public interface CciIncomePoolRepository {

    /**
     * 加锁读取资金池行
     *
     * <p>行锁在调用方事务内生效; 池未初始化时返回 null</p>
     *
     * @return 资金池, 未初始化返回 null
     */
    CciIncomePoolDTO getForUpdate();

    /**
     * 只读快照读取资金池行
     *
     * <p>不加锁, 供后台展示; 池未初始化时返回 null</p>
     *
     * @return 资金池, 未初始化返回 null
     */
    CciIncomePoolDTO get();

    /**
     * 新增资金池行
     *
     * @param pool 初始资金池
     */
    void save(CciIncomePoolDTO pool);

    /**
     * 回写资金池
     *
     * @param pool 更新后的资金池
     */
    void update(CciIncomePoolDTO pool);
}
