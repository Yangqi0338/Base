package com.newzkl.platform.base.biz.finance.infrastructure.dao;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseRollOutDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyAuditReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.RollOutApplyQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.RollOutApplyVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * AccountPurseRollOutDAO继承基类
 */
@Mapper
public interface AccountPurseRollOutDAO extends BaseMapper<AccountPurseRollOutDO> {

    default BaseLambdaQueryWrapper<AccountPurseRollOutDO> getLw(RollOutApplyQuery query) {
        BaseLambdaQueryWrapper<AccountPurseRollOutDO> queryWrapper = new BaseLambdaQueryWrapper<AccountPurseRollOutDO>()
                .notEmptyEq(AccountPurseRollOutDO::getCreatorId, query.getAccountId())
                .notEmptyEq(AccountPurseRollOutDO::getAccountType, query.getAccountType())
                .notEmptyEq(AccountPurseRollOutDO::getPurseType, query.getPurseType())
                .notEmptyIn(AccountPurseRollOutDO::getAuditState, query.getAuditStateList())
                .notEmptyEq(AccountPurseRollOutDO::getId, query.getId())
                .notEmptyGe(AccountPurseRollOutDO::getCreateTime, query.getApplyTimeL())
                .notEmptyLe(AccountPurseRollOutDO::getCreateTime, query.getApplyTimeR());
        queryWrapper.orderBy(query);
        return queryWrapper;
    }

    /**
     * 汇总转出申请金额
     *
     * <p>钱包「提现中/已提现金额」口径: 指定审核状态集合的申请金额 (apply_amount) 合计</p>
     *
     * @param query 转出申请查询 (accountId/accountType/purseType/auditStateList, auditStateList 必带)
     * @return 申请金额合计, 无行返回 0
     */
    Money sumApplyAmount(RollOutApplyQuery query);

    /**
     * 更新转出申请三方到账结果
     *
     * @param applyId
     * @param tripartiteState
     * @param tripartiteTradeNo
     * @return
     */
    int alterRollOutTripartiteState(@Param("applyId") Long applyId, @Param("tripartiteState") Integer tripartiteState, @Param("tripartiteTradeNo") String tripartiteTradeNo);

    /**
     * 转出申请审核
     *
     * @param req
     * @return
     */
    int rollOutApplyAudit(RollOutApplyAuditReq req);
}
