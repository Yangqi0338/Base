package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionRandomInfo;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreDTO;
import com.newzkl.platform.base.biz.store.model.store.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.store.res.StoreSearchRes;
import com.newzkl.platform.base.biz.store.model.store.res.StoreRes;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreRepository;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreDO;
import com.newzkl.platform.base.biz.store.domain.adapt.api.UserFollowApi;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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
        // 不能修改门店类型
        storeDTO.setCategoryId(null);
        return storeDAO.update(TransferUtils.transfer(storeDTO, StoreDO::new), new BaseLambdaQueryWrapper<StoreDO>()
                .notEmptyEq(StoreDO::getId, storeDTO.getId())
                .notEmptyEq(StoreDO::getChannelId, storeDTO.getChannelId())
        );
    }

    @Override
    public StoreDTO store(StoreQuery query) {
        return TransferUtils.transfer(getOne(storeDAO, storeDAO.getLw(query)), StoreDTO.class);
    }


    @Override
    public Page<StoreDTO> storePage(StoreQuery query) {
        return TransferUtils.transferPage(
                storeDAO.selectPage(RepositorySupport.page(query), storeDAO.getLw(query)), StoreDTO::new);
    }
}
