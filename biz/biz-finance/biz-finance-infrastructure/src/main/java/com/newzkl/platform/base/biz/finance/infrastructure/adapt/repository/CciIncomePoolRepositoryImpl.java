package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.CciIncomePoolRepository;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.CciIncomePoolDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.CciIncomePoolDO;
import com.newzkl.platform.base.biz.finance.model.cci.dto.CciIncomePoolDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * CCI 资金池仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciIncomePoolRepositoryImpl implements CciIncomePoolRepository {

    private final CciIncomePoolDAO cciIncomePoolDAO;

    /**
     * 加锁读取资金池行
     *
     * <p>{@code FOR UPDATE} 行锁在调用方事务内生效, 换算与回写串行化</p>
     *
     * @return 资金池, 未初始化返回 null
     */
    @Override
    public CciIncomePoolDTO getForUpdate() {
        CciIncomePoolDO entity = cciIncomePoolDAO.selectOne(new LambdaQueryWrapper<CciIncomePoolDO>()
                .orderByAsc(CciIncomePoolDO::getId)
                .last("FOR UPDATE"));
        return entity == null ? null : TransferUtils.transfer(entity, CciIncomePoolDTO.class);
    }

    /**
     * 只读快照读取资金池行
     *
     * <p>普通快照读, 不加锁, 供后台展示</p>
     *
     * @return 资金池, 未初始化返回 null
     */
    @Override
    public CciIncomePoolDTO get() {
        CciIncomePoolDO entity = cciIncomePoolDAO.selectOne(new LambdaQueryWrapper<CciIncomePoolDO>()
                .orderByAsc(CciIncomePoolDO::getId)
                .last("LIMIT 1"));
        return entity == null ? null : TransferUtils.transfer(entity, CciIncomePoolDTO.class);
    }

    /**
     * 新增资金池行
     *
     * @param pool 初始资金池
     */
    @Override
    public void save(CciIncomePoolDTO pool) {
        cciIncomePoolDAO.insert(TransferUtils.transfer(pool, CciIncomePoolDO.class));
    }

    /**
     * 回写资金池
     *
     * @param pool 更新后的资金池
     */
    @Override
    public void update(CciIncomePoolDTO pool) {
        CciIncomePoolDO entity = new CciIncomePoolDO();
        entity.setId(pool.getId());
        entity.setTotalCapital(pool.getTotalCapital());
        entity.setVirtualCapital(pool.getVirtualCapital());
        cciIncomePoolDAO.updateById(entity);
    }
}
