package com.newzkl.platform.base.biz.finance.infrastructure.dao;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.AccountPurseDO;
import com.newzkl.platform.base.biz.finance.model.purse.dto.PurseAggregateDTO;
import com.newzkl.platform.base.biz.finance.model.purse.req.AccountPurseQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.BatchAccountPurseQuery;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * AccountPurseDAO继承基类
 *
 * @author 86176
 */
@Mapper
public interface AccountPurseDAO extends BaseMapper<AccountPurseDO> {

    /**
     * 构建客户钱包查询条件
     *
     * <p>无显式排序时按钱包类型升序 (purseType)，保证同一账号多钱包的返回顺序稳定
     * (前端按类型取余额，顺序漂移会造成展示跳动)。{@code orderByAsc} 返回父类
     * {@code LambdaQueryWrapper}，故先落变量再返回，不参与条件链。</p>
     *
     * @param req 钱包查询条件
     * @return 条件包装器
     */
    default BaseLambdaQueryWrapper<AccountPurseDO> getLw(AccountPurseQuery req) {
        BaseLambdaQueryWrapper<AccountPurseDO> wrapper = new BaseLambdaQueryWrapper<AccountPurseDO>()
                .notEmptyIn(AccountPurseDO::getAccountId, req.getAccountIdList())
                .notEmptyEq(AccountPurseDO::getAccountType, req.getAccountType())
                .notEmptyIn(AccountPurseDO::getPurseType, req.getPurseTypeList());
        wrapper.orderBy(req);
        return wrapper;
    }

    /**
     * 汇总钱包科目全部用户当前余额与累计入账
     *
     * @param purseType 钱包科目编码
     * @return 聚合结果 (分为单位的 Money), 无行时两项均为 0
     */
    PurseAggregateDTO sumPurseAggregate(@Param("purseType") Integer purseType);

}
