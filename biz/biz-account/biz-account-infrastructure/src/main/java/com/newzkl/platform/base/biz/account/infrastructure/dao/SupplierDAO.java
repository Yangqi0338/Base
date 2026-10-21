package com.newzkl.platform.base.biz.account.infrastructure.dao;
import com.newzkl.platform.base.common.core.mybatis.support.BaseQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.infrastructure.mybatis.model.BizCountMap;
import com.newzkl.platform.base.common.ddd.model.vo.EditColumnVO;
import com.newzkl.platform.base.biz.account.infrastructure.entity.SupplierDO;
import com.newzkl.platform.base.biz.account.model.req.SupplierQuery;
import com.newzkl.platform.base.biz.account.model.vo.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 供应商
 *
 * @author fang
 */
@Mapper
public interface SupplierDAO extends BaseMapper<SupplierDO> {

    void changeColumn(@Param("id") Long id, @Param("fromColumn") String fromColumn, @Param("toColumn") String toColumn);

    void resetColumn(@Param("id") Long id, @Param("columnList") List<String> columnList);


    void resetUserOrderCount();


    default BaseLambdaQueryWrapper<SupplierDO> getLw(SupplierQuery query) {
        BaseLambdaQueryWrapper<SupplierDO> wrapper = new BaseLambdaQueryWrapper<SupplierDO>()
                .notEmptyIn(SupplierDO::getId, query.getIdList())
                .notEmptyIn(SupplierDO::getState, query.getStateList())
                .notEmptyEq(SupplierDO::getPromisePayState, query.getPromisePayState())
                .notEmptyEq(SupplierDO::getPeriodSetState, query.getPeriodSetState())
                .between(SupplierDO::getCreateTime, query.getCreateTime())
                .notEmptyEq(SupplierDO::getCompanyAreaCode, query.getCompanyAreaCode())
                .notEmptyLike(SupplierDO::getName, query.getCompanyName())
                .notEmptyIn(SupplierDO::getAuditState, query.getAuditStateList());
        // 行业列是逗号分隔串, LIKE 会误命中 (筛 1 也命中 11/101), 用 FIND_IN_SET 精确匹配
        // (apply 返回父类 LambdaQueryWrapper, 必须放到链尾单独调用, 否则后续 Base 扩展方法不可见)
        wrapper.apply(query.getIndustryId() != null, "FIND_IN_SET({0}, IFNULL(industry_id_list, ''))", query.getIndustryId());
        // 排序由查询对象携带 sortField/sortMode, 与 SpuDAO/AccountDAO 同口径 (返回值类型不同, 不参与条件链)
        wrapper.orderBy(query);
        return wrapper;
    }

    default BaseQueryWrapper<SupplierDO> getJoinQw(SupplierQuery query) {
        return getLw(query)
                .unwrapAlias()
                .notEmptyLike("a.username", query.getUsername())
                .notEmptyEq("a.invite_account_id", query.getInviteId())
                ;
    }

    /**
     * 和account进行关联查询
     * account alias a. supplier not alias
     */
    BizCountMap countWithAccountByCondition(@Param("query") SupplierQuery query, @Param(Constants.WRAPPER) BaseQueryWrapper<SupplierDO> queryWrapper);

    int columnByQuery(@Param("columnList") List<EditColumnVO> columnList, @Param(Constants.WRAPPER) BaseLambdaQueryWrapper<SupplierDO> queryWrapper);

    Page<SupplierAccountVO> pageListWithAccount(Page<Object> page, @Param(Constants.WRAPPER) BaseQueryWrapper<SupplierDO> queryWrapper);
}
