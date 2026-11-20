package com.newzkl.platform.base.biz.account.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.account.domain.repository.LevelRepository;
import com.newzkl.platform.base.biz.account.infrastructure.dao.AccountLevelDAO;
import com.newzkl.platform.base.biz.account.infrastructure.entity.LevelDO;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.vo.LevelVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 等级仓储实现
 *
 * @author KC
 */
@Repository("accountLevelRepositoryImpl")
@RequiredArgsConstructor
public class LevelRepositoryImpl implements LevelRepository {

    private final AccountLevelDAO levelDAO;

    @Override
    public Long save(LevelVO level) {
        LevelDO levelDO = TransferUtils.transfer(level, LevelDO::new);
        levelDAO.insertOrUpdate(levelDO);
        return levelDO.getId();
    }

    @Override
    public List<LevelVO> list(LevelQuery query) {
        List<LevelDO> levelList = levelDAO.selectList(levelDAO.getLw(query));
        return TransferUtils.transfers(levelList, LevelVO::new);
    }
}
