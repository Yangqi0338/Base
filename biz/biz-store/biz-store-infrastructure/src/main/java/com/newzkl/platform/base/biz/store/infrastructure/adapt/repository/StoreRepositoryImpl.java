package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.common.ddd.model.auth.SecurityUtils;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionApi;
import com.newzkl.platform.base.biz.store.domain.adapt.api.DistributionRandomInfo;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaUpdateWrapper;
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
public class StoreRepositoryImpl implements StoreRepository {

    private final StoreDAO storeDAO;
    private final DistributionApi distributionApi;
    private final UserFollowApi userFollowApi;
    @Override
    public Long storeSave(StoreDTO storeDTO) {
        StoreDO storeDO = TransferUtils.transfer(storeDTO, StoreDO::new);
        // StoreDO 字段为 categoryId, 与 Store.type 字段名不一致, 拷贝不到, 手动映射
        storeDO.setCategoryId(storeDTO.getType());
        storeDAO.insert(storeDO);
        return storeDO.getId();
    }
    @Override
    public int storeEdit(StoreDTO storeDTO) {
        // 不能修改门店类型
        storeDTO.setType(null);
        return storeDAO.update(TransferUtils.transfer(storeDTO, StoreDO::new), new BaseLambdaQueryWrapper<StoreDO>()
                .notEmptyEq(StoreDO::getId, storeDTO.getId())
                .notEmptyEq(StoreDO::getChannelId, storeDTO.getChannelId())
        );
    }

    @Override
    public StoreDTO store(Long storeId) {
        return transferStore(storeDAO.selectById(storeId));
    }

    @Override
    public List<StoreDTO> storeList(List<Long> storeIdList) {
        return TransferUtils.transfers(storeDAO.selectByIds(storeIdList), this::transferStore);
    }

    @Override
    public StoreDTO storeByChannelId(Long channelId) {
        return transferStore(storeDAO.selectOne(new LambdaQueryWrapper<StoreDO>().eq(StoreDO::getChannelId, channelId)));
    }

    @Override
    public Page<StoreRes> storePage(StoreQuery storeQueryReq) {
        BaseLambdaQueryWrapper<StoreDO> wrapper = storeDAO.buildQueryWrapper(TransferUtils.transfer(storeQueryReq, StoreDO::new));
        wrapper.notEmptyIn(StoreDO::getId, storeQueryReq.getIdList());
        return TransferUtils.transferPage(storeDAO.selectPage(com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport.page(storeQueryReq), wrapper), StoreRes::new,(source, target) -> {
            // StoreDO 字段为 categoryId, 与 StoreRes.type 字段名不一致, 拷贝不到, 手动映射
            target.setType(source.getCategoryId());
            target.setFanNumber(userFollowApi.countFollower(source.getChannelId()));
        });
    }

    @Override
    public void cancelModelShop() {
        storeDAO.update(new BaseLambdaUpdateWrapper<StoreDO>().set(StoreDO::getModelShopId, null).eq(StoreDO::getId, SecurityUtils.getAccountId()));
    }

    @Override
    public Page<StoreSearchRes> storeSearchPage(StoreQuery storeQueryReq) {
        Page<StoreSearchRes> page = TransferUtils.transferPage(this.storePage(storeQueryReq), StoreSearchRes::new);
        List<StoreSearchRes> records = page.getRecords();
        if (CollUtil.isNotEmpty(records)) {
            List<Long> collect = records.stream().map(StoreSearchRes::getId).collect(Collectors.toList());
            Map<Long, List<DistributionRandomInfo>> longListMap = distributionApi.queryRandomDistributionByStoreIdList(collect, 3);
            records.forEach(v -> {
                List<DistributionRandomInfo> voList = longListMap.get(v.getId());
                List<StoreSearchRes.GoodsVO> goodsVOList = TransferUtils.transfers(voList, StoreSearchRes.GoodsVO::new, (source, target) -> {
                    target.setDistributionId(source.getId());
                });
                v.setGoodsVOList(goodsVOList);
            });
        }
        return page;
    }

    @Override
    public List<StoreDTO> getStoreList(StoreDTO storeDTO) {
        BaseLambdaQueryWrapper<StoreDO> wrapper = new BaseLambdaQueryWrapper<StoreDO>()
                .notEmptyEq(StoreDO::getId, storeDTO.getId())
                .notEmptyEq(StoreDO::getName, storeDTO.getName())
                .notEmptyEq(StoreDO::getChannelId, storeDTO.getChannelId())
//                .notEmptyEq(StoreDO::getModelShopId, storeDTO.getModelShopId())
//                .notEmptyEq(StoreDO::getCategoryId, store.getType())
//                .notEmptyEq(StoreDO::getIsModelShop, storeDTO.getIsModelShop())
                .notEmptyEq(StoreDO::getStyleCode, storeDTO.getStyleCode());
        return TransferUtils.transfers(storeDAO.selectList(wrapper), this::transferStore);
    }

    /**
     * StoreDO -> Store 转换
     *
     * <p>StoreDO 的分类字段为 categoryId, 与 Store.type 字段名不一致,
     * TransferUtils 按字段名拷贝会丢失, 此处统一手动映射。</p>
     */
    private StoreDTO transferStore(StoreDO storeDO) {
        StoreDTO storeDTO = TransferUtils.transfer(storeDO, StoreDTO::new);
        if (storeDO != null) {
            storeDTO.setType(storeDO.getCategoryId());
        }
        return storeDTO;
    }
}
