package com.newzkl.platform.base.biz.finance.infrastructure.dao;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseAlterRecordDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseAlterRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.vo.AccountPurseAlterRecordVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * AccountPurseAlterRecordDAO继承基类
 */
@Mapper
public interface AccountPurseAlterRecordDAO extends BaseMapper<AccountPurseAlterRecordDO> {

    default LambdaQueryWrapper<AccountPurseAlterRecordDO> getLw(AccountPurseAlterRecordQuery query) {
        LambdaQueryWrapper<AccountPurseAlterRecordDO> queryWrapper = new BaseLambdaQueryWrapper<AccountPurseAlterRecordDO>()
                .notEmptyEq(AccountPurseAlterRecordDO::getAccountId, query.getAccountId())
                // 流水号筛选: 前端把「流水号」包成 idList 下发 (见 main-admin finance 各明细页)
                .notEmptyIn(AccountPurseAlterRecordDO::getId, query.getIdList())
                .notEmptyEq(AccountPurseAlterRecordDO::getPurseType, query.getPurseType())
                .notEmptyIn(AccountPurseAlterRecordDO::getAlterType, query.getAlterTypeList())
                .notEmptyEq(AccountPurseAlterRecordDO::getEarningAlterType, query.getEarningAlterType())
                .notEmptyEq(AccountPurseAlterRecordDO::getJoinRecordKey, query.getJoinRecordKey())
                .between(AccountPurseAlterRecordDO::getCreateTime, query.getCreateTime())
                // 客户类型为空时不能落 `account_type = null`(恒不命中), 必须不拼该条件:
                // 平台端 accountMovementDetails / alterRecords 未传 accountType 的场景全靠这一点
                .notEmptyEq(AccountPurseAlterRecordDO::getAccountType, query.getAccountType())
                .orderByDesc(AccountPurseAlterRecordDO::getId);
        return queryWrapper;
    }

    /**
     * 查询供应商结算数据
     *
     * @param remark
     * @return
     */
    Money querySupplierSettleData(@Param("remark") Integer remark);

    /**
     * 查询渠道商提现记录
     *
     * <p>变动记录表 与 提现申请表(审核中) 的 union all, 按创建时间倒序</p>
     *
     * @param page 分页参数
     * @param query 查询条件
     * @return 提现记录分页
     */
    Page<AccountPurseAlterRecordVO> queryChannelRollOutRecords(Page<?> page, @Param("query") AccountPurseAlterRecordQuery query);
}
