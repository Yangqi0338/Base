package com.newzkl.platform.base.biz.account.domain.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.account.model.req.cmd.PackUpCheckCommand;
import com.newzkl.platform.base.biz.account.domain.repository.LevelRepository;
import com.newzkl.platform.base.biz.account.domain.service.LevelDomain;
import com.newzkl.platform.base.biz.account.domain.service.PackGoodsDomain;
import com.newzkl.platform.base.biz.account.model.assembler.LevelAssembler;
import com.newzkl.platform.base.biz.account.model.assembler.PackAssembler;
import com.newzkl.platform.base.biz.account.model.level.req.LevelQuery;
import com.newzkl.platform.base.biz.account.model.level.req.LevelReq;
import com.newzkl.platform.base.biz.account.model.level.res.LevelRes;
import com.newzkl.platform.base.biz.account.model.level.vo.ConditionVO;
import com.newzkl.platform.base.biz.account.model.level.vo.LevelVO;
import com.newzkl.platform.base.biz.account.model.level.vo.PackCondition;
import com.newzkl.platform.base.biz.account.model.level.vo.PermissionVO;
import com.newzkl.platform.base.biz.account.model.pack.req.PackGoodsCommand;
import com.newzkl.platform.base.biz.account.model.pack.res.PackGoodsRes;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.PackGoodsInfo;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 等级领域服务实现
 *
 * <p>迁移自旧 {@code com.zkl.scm.user.domain.level.service.impl.LevelDomainImpl}。
 * 旧实现直连 {@code @DubboReference IPackGoodsFacade}, PackGoods 迁回本域后直连 {@link PackGoodsDomain}</p>
 *
 * @author KC
 */
@Service("accountLevelDomainImpl")
@RequiredArgsConstructor
public class LevelDomainImpl implements LevelDomain {

    /**
     * 入会礼包默认等级值 (旧实现硬编码为 1, 保留该语义)
     */
    private static final int DEFAULT_LEVEL_VALUE = 1;

    private final LevelRepository levelRepository;
    private final LevelAssembler assembler;
    private final PackGoodsDomain packGoodsDomain;
    private final PackAssembler packAssembler;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long save(LevelReq req) {
        LevelVO level = assembler.req2VO(req);
        level.setValue(DEFAULT_LEVEL_VALUE);

        // 入会礼包只有这一个修改入口, 升级条件与直推礼包配置改为必填
        ConditionVO condition = level.getCondition();
        PermissionVO permission = level.getPermission();
        if (condition == null || condition.getPack() == null
                || permission == null || permission.getDirectConfig() == null
                || !permission.getDirectConfig().checkActiveDirectPack()) {
            throw new PlatformException(BaseErrorCode.PARAM, "等级升级条件");
        }

        PackCondition pack = condition.getPack();
        PackGoodsCommand packGoodsCommand = new PackGoodsCommand();
        packGoodsCommand.setId(pack.getPackGoodsId());
        packGoodsCommand.setType(level.getType());
        packGoodsCommand.setLevel(level.getValue());
        packGoodsCommand.setImg(pack.getPackImg());
        packGoodsCommand.setAmount((int) pack.getAmount().getCent());
        packGoodsCommand.setName(pack.getPackName());
        pack.setPackGoodsId(packGoodsDomain.packGoodsSave(packGoodsCommand));

        return levelRepository.save(level);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long update(LevelReq req) {
        if (req.getId() == null) {
            throw new PlatformException(BaseErrorCode.NODATA, "等级");
        }
        return save(req);
    }

    @Override
    public List<LevelRes> pageList(LevelQuery query) {
        return TransferUtils.transfers(levelRepository.pageList(query).getRecords(), assembler::vo2Res);
    }

    @Override
    public List<LevelRes> list(LevelQuery query) {
        return TransferUtils.transfers(levelRepository.list(query), assembler::vo2Res);
    }

    @Override
    public LevelRes findByQuery(LevelQuery query) {
        query.setPageSize(1);
        return CollUtil.getFirst(list(query));
    }

    @Override
    public PackGoodsInfo levelPack(AccountEnum.Identity identity) {
        PackGoodsRes res = packGoodsDomain.findByTypeAndLevel(identity, DEFAULT_LEVEL_VALUE);
        return packAssembler.res2Info(res);
    }

    @Override
    public Integer packUpCheck(PackUpCheckCommand checkCommand) {
        return 0;
    }
}
