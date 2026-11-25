package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository.cci;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.cci.CciActivityAwardRepository;
import com.newzkl.platform.base.biz.market.infrastructure.dao.cci.CciActivityAwardDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.cci.CciActivityAwardDO;
import com.newzkl.platform.base.biz.market.model.dto.cci.CciActivityAwardDTO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;

/**
 * CCI 分销活动奖励配置仓储实现
 *
 * @author noah
 */
@Repository
@RequiredArgsConstructor
public class CciActivityAwardRepositoryImpl extends RepositorySupport implements CciActivityAwardRepository {

    private final CciActivityAwardDAO cciActivityAwardDAO;

    @Override
    public List<CciActivityAwardDTO> listByActivityId(Long activityId) {
        LambdaQueryWrapper<CciActivityAwardDO> wrapper = new LambdaQueryWrapper<CciActivityAwardDO>()
                .eq(CciActivityAwardDO::getActivityId, activityId)
                .orderByAsc(CciActivityAwardDO::getGeneration);
        List<CciActivityAwardDO> entityList = cciActivityAwardDAO.selectList(wrapper);
        return TransferUtils.transfers(entityList, CciActivityAwardDTO.class);
    }

    @Override
    public int deleteByActivityId(Long activityId) {
        LambdaQueryWrapper<CciActivityAwardDO> wrapper = new LambdaQueryWrapper<CciActivityAwardDO>()
                .eq(CciActivityAwardDO::getActivityId, activityId);
        return cciActivityAwardDAO.delete(wrapper);
    }

    @Override
    public int batchCreate(List<CciActivityAwardDTO> list) {
        if (list == null || list.isEmpty()) {
            return 0;
        }
        List<CciActivityAwardDO> entityList = TransferUtils.transfers(list, CciActivityAwardDO.class);
        cciActivityAwardDAO.insert(entityList);
        return entityList.size();
    }
}
