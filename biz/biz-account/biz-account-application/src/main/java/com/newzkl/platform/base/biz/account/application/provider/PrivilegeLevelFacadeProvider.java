package com.newzkl.platform.base.biz.account.application.provider;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import com.newzkl.platform.base.biz.account.facade.PrivilegeLevelFacade;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcVO;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 权益等级只读契约实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class PrivilegeLevelFacadeProvider implements PrivilegeLevelFacade {

    private final LevelDomain levelDomain;

    @Override
    public PrivilegeLevelRpcVO getLevel(PrivilegeLevelRpcQuery query) {
        LevelQuery levelQuery = new LevelQuery();
        levelQuery.setId(query.getLevelId());
        LevelRes level = CollUtil.getFirst(levelDomain.list(levelQuery));
        return level == null ? null : toRpcVO(level);
    }

    @Override
    public List<PrivilegeLevelRpcVO> listLevels(PrivilegeLevelListRpcQuery query) {
        LevelQuery levelQuery = new LevelQuery();
        levelQuery.setType(query.getClient());
        levelQuery.setPlanType(query.getPlanType());
        return TransferUtils.transfers(levelDomain.list(levelQuery), this::toRpcVO);
    }

    /**
     * 等级出参转只读视图
     *
     * @param level 等级出参
     * @return 只读视图
     */
    private PrivilegeLevelRpcVO toRpcVO(LevelRes level) {
        PrivilegeLevelRpcVO rpcVO = TransferUtils.transfer(level, PrivilegeLevelRpcVO::new);
        // 领域模型以 type 承载端, 对外契约字段名为 client
        rpcVO.setClient(level.getType());
        return rpcVO;
    }
}
