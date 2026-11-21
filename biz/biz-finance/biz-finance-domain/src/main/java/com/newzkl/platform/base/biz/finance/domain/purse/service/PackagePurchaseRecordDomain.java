package com.newzkl.platform.base.biz.finance.domain.purse.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PackagePurchaseRecordVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;

import java.util.List;

/**
 * 套餐购买记录领域服务
 */
public interface PackagePurchaseRecordDomain {

    /**
     * 三方支付下单时预占一条待支付记录
     *
     * @param req 购买记录
     */
    void reserve(PackagePurchaseRecordReq req);

    /**
     * 免费与余额购买成功后直接写入购买成功记录
     *
     * @param req 购买记录
     */
    void recordSuccess(PackagePurchaseRecordReq req);

    /**
     * 按购买单号把待支付记录确认为购买成功
     *
     * @param purchaseNo 购买单号
     */
    void confirmSuccess(String purchaseNo);

    /**
     * 按购买单号把待支付记录关闭为已关闭
     *
     * @param purchaseNo 购买单号
     */
    void close(String purchaseNo);

    /**
     * 统计已购次数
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
