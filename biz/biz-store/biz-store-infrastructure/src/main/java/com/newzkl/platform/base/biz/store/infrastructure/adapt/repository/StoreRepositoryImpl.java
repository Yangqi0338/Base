package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.biz.store.model.dto.StoreDTO;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreDO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
* 门店
* @author fang
*/
@Repository
@RequiredArgsConstructor
public class StoreRepositoryImpl extends RepositorySupport implements StoreRepository {

    private final StoreDAO storeDAO;

    @Override
    public Long storeSave(StoreDTO storeDTO) {
        StoreDO storeDO = TransferUtils.transfer(storeDTO, StoreDO::new);
        storeDAO.insertOrUpdate(storeDO);
        return storeDO.getId();
    }

    @Override
    public int storeEdit(StoreDTO storeDTO) {
        StoreQuery query = new StoreQuery();
        query.setId(storeDTO.getId());
        query.setChannelId(storeDTO.getChannelId());
        return storeDAO.update(TransferUtils.transfer(storeDTO, StoreDO::new),
                storeDAO.getLw(query)
        );
    }

    @Override
    public StoreDTO store(StoreQuery query) {
        return TransferUtils.transfer(getOne(storeDAO, storeDAO.getLw(query)), StoreDTO.class);
    }

    @Override
    public List<StoreDTO> storeList(StoreQuery query) {
        return TransferUtils.transfers(storeDAO.selectList(storeDAO.getLw(query)), StoreDTO.class);
    }

    @Override
    public Page<StoreDTO> storePage(StoreQuery query) {
        return TransferUtils.transferPage(
                storeDAO.selectPage(RepositorySupport.page(query), storeDAO.getLw(query)), StoreDTO::new);
    }

    @Override
    public long storeCount() {
        return storeDAO.selectCount(null);
    }



    @Override
    public void increaseTotalSellNum(Long storeId, Long delta) {
        if (storeId == null || delta == null || delta <= 0) {
            return;
        }
        storeDAO.update(null, new LambdaUpdateWrapper<StoreDO>()
                .eq(StoreDO::getId, storeId)
                .setSql("total_sell_num = IFNULL(total_sell_num, 0) + " + delta));
    }

    @Override
    public void increasePayStats(Long storeId, Money payAmount) {
        if (storeId == null) {
            return;
        }
        long amountCent = Money.isNull(payAmount) ? 0L : payAmount.getCent();
        storeDAO.update(null, new LambdaUpdateWrapper<StoreDO>()
                .eq(StoreDO::getId, storeId)
                .setSql("total_pay_order_count = IFNULL(total_pay_order_count, 0) + 1")
                .setSql("total_pay_amount = IFNULL(total_pay_amount, 0) + " + amountCent));
    }
}
