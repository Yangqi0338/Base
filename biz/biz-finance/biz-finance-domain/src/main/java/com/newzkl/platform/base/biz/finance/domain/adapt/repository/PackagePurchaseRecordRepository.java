package com.newzkl.platform.base.biz.finance.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PackagePurchaseRecordVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

import java.util.List;

/**
 * 套餐购买记录仓储
 */
public interface PackagePurchaseRecordRepository {

    /**
     * 写入一条购买记录
     *
     * @param req 购买记录
     * @param state 记录状态
     */
    void save(PackagePurchaseRecordReq req, PaymentEnum.PayState state);

    /**
     * 把待支付记录确认为购买成功
     *
     * @param purchaseNo 购买单号
     * @return 更新行数
     */
    int confirm(String purchaseNo);

    /**
     * 把待支付记录关闭为已关闭
     *
     * @param purchaseNo 购买单号
     * @return 更新行数
     */
    int close(String purchaseNo);

    /**
     * 统计已购次数
     *
     * <p>待支付与购买成功计入, 已关闭不计入</p>
     *
     * @param accountId 购买人ID
     * @param accountType 客户类型
     * @param packageIds 套餐ID集合
     * @return 已购次数
     */
    long countPurchased(Long accountId, PurseEnum.User accountType, List<Long> packageIds);

    /**
     * 分页查询购买成功记录
     *
     * @param query 查询条件
     * @return 购买记录分页
     */
    Page<PackagePurchaseRecordVO> queryPage(PackagePurchaseRecordQuery query);
}
