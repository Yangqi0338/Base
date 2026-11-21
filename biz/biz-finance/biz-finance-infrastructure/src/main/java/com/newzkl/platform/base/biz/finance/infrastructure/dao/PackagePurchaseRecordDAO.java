package com.newzkl.platform.base.biz.finance.infrastructure.dao;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.PackagePurchaseRecordDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import org.apache.ibatis.annotations.Mapper;

/**
 * 套餐购买记录持久化接口
 */
@Mapper
public interface PackagePurchaseRecordDAO extends BaseMapper<PackagePurchaseRecordDO> {

    /**
     * 组装购买记录分页查询条件
     *
     * <p>查询只返回购买成功记录, 未指定排序时按主键倒序</p>
     *
     * @param query 查询条件
     * @return 查询包装器
     */
    default BaseLambdaQueryWrapper<PackagePurchaseRecordDO> getLw(PackagePurchaseRecordQuery query) {
        BaseLambdaQueryWrapper<PackagePurchaseRecordDO> queryWrapper =
                new BaseLambdaQueryWrapper<>(PackagePurchaseRecordDO.class);
        queryWrapper.eq(PackagePurchaseRecordDO::getState, PaymentEnum.PayState.SUCCESS);
        queryWrapper.notEmptyEq(PackagePurchaseRecordDO::getAccountId, query.getAccountId())
                .notEmptyEq(PackagePurchaseRecordDO::getAccountType, query.getAccountType())
                .notEmptyEq(PackagePurchaseRecordDO::getPackageType, query.getPackageType())
                .notEmptyIn(PackagePurchaseRecordDO::getPackageId, query.getPackageIdList())
                .notEmptyLike(PackagePurchaseRecordDO::getNickname, query.getNickname())
                .between(PackagePurchaseRecordDO::getCreateTime, query.getCreateTime());
        if (CollUtil.isEmpty(query.getSortItems())) {
            queryWrapper.orderByDesc(PackagePurchaseRecordDO::getId);
        } else {
            queryWrapper.orderBy(query);
        }
        return queryWrapper;
    }

    /**
     * 把待支付记录确认为购买成功
     *
     * <p>只更新待支付记录, 重复调用不产生副作用</p>
     *
     * @param purchaseNo 购买单号
     * @return 更新行数
     */
    default int confirm(String purchaseNo) {
        return update(null, new LambdaUpdateWrapper<PackagePurchaseRecordDO>()
                .eq(PackagePurchaseRecordDO::getPurchaseNo, purchaseNo)
                .eq(PackagePurchaseRecordDO::getState, PaymentEnum.PayState.PENDING)
                .set(PackagePurchaseRecordDO::getState, PaymentEnum.PayState.SUCCESS));
    }

    /**
     * 把待支付记录关闭为已关闭
     *
     * <p>只更新待支付记录, 重复调用不产生副作用</p>
     *
     * @param purchaseNo 购买单号
     * @return 更新行数
     */
    default int close(String purchaseNo) {
        return update(null, new LambdaUpdateWrapper<PackagePurchaseRecordDO>()
                .eq(PackagePurchaseRecordDO::getPurchaseNo, purchaseNo)
                .eq(PackagePurchaseRecordDO::getState, PaymentEnum.PayState.PENDING)
                .set(PackagePurchaseRecordDO::getState, PaymentEnum.PayState.CLOSED));
    }
}
