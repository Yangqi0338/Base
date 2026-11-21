package com.newzkl.platform.base.biz.finance.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.finance.domain.adapt.repository.PackagePurchaseRecordRepository;
import com.newzkl.platform.base.biz.finance.infrastructure.dao.PackagePurchaseRecordDAO;
import com.newzkl.platform.base.biz.finance.infrastructure.entity.PackagePurchaseRecordDO;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordQuery;
import com.newzkl.platform.base.biz.finance.model.purse.req.PackagePurchaseRecordReq;
import com.newzkl.platform.base.biz.finance.model.purse.vo.PackagePurchaseRecordVO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 套餐购买记录仓储实现
 */
@Repository
@RequiredArgsConstructor
public class PackagePurchaseRecordRepositoryImpl extends RepositorySupport
        implements PackagePurchaseRecordRepository {

    private final PackagePurchaseRecordDAO packagePurchaseRecordDAO;

    @Override
    public void save(PackagePurchaseRecordReq req, PaymentEnum.PayState state) {
        PackagePurchaseRecordDO record = TransferUtils.transfer(req, PackagePurchaseRecordDO.class);
        record.setState(state);
        packagePurchaseRecordDAO.insert(record);
    }

    @Override
    public int confirm(String purchaseNo) {
        return packagePurchaseRecordDAO.confirm(purchaseNo);
    }

    @Override
    public int close(String purchaseNo) {
        return packagePurchaseRecordDAO.close(purchaseNo);
    }

    @Override
    public long countPurchased(Long accountId, PurseEnum.User accountType, List<Long> packageIds) {
        if (accountId == null || accountType == null || CollUtil.isEmpty(packageIds)) {
            return 0L;
        }
        BaseLambdaQueryWrapper<PackagePurchaseRecordDO> queryWrapper =
                new BaseLambdaQueryWrapper<>(PackagePurchaseRecordDO.class);
        queryWrapper.eq(PackagePurchaseRecordDO::getAccountId, accountId)
                .eq(PackagePurchaseRecordDO::getAccountType, accountType)
                .in(PackagePurchaseRecordDO::getPackageId, CollUtil.distinct(packageIds))
                .in(PackagePurchaseRecordDO::getState,
                        List.of(PaymentEnum.PayState.PENDING, PaymentEnum.PayState.SUCCESS));
        Long count = packagePurchaseRecordDAO.selectCount(queryWrapper);
        return count == null ? 0L : count;
    }

    @Override
    public Page<PackagePurchaseRecordVO> queryPage(PackagePurchaseRecordQuery query) {
        Page<PackagePurchaseRecordDO> page = packagePurchaseRecordDAO.selectPage(RepositorySupport.page(query),
                packagePurchaseRecordDAO.getLw(query));
        return TransferUtils.transferPage(page, PackagePurchaseRecordVO.class);
    }
}
