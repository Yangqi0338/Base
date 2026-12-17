package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreDAO;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreGoodsDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreDO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreGoodsDO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionCategoryVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@code DistributionRepository} 实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class StoreGoodsRepositoryImpl extends RepositorySupport implements StoreGoodsRepository {

    /**
     * 推荐门店取数条数, 接口 javadoc 明确"按销量排序返回10个"
     */
    private static final int RECOMMENDATION_STORE_LIMIT = 10;

    private static final int RECOMMENDATION_DISTRIBUTION_LIMIT = 10;

    private final StoreGoodsDAO storeGoodsDAO;
    private final StoreDAO storeDAO;

    @Override
    public Map<Long, String> mapStoreNames(List<Long> storeIds) {
        if (CollUtil.isEmpty(storeIds)) {
            return Map.of();
        }
        return storeDAO.selectBatchIds(storeIds).stream()
                .filter(store -> store.getName() != null)
                .collect(Collectors.toMap(StoreDO::getId, StoreDO::getName, (left, right) -> left));
    }

    @Override
    public int update(StoreGoodsDTO dto, StoreGoodsQuery query) {
        if (query == null) {
            return storeGoodsDAO.updateById(TransferUtils.transfer(dto, StoreGoodsDO.class));
        }
        return storeGoodsDAO.update(TransferUtils.transfer(dto, StoreGoodsDO.class), storeGoodsDAO.getLw(query));
    }

    @Override
    public void batchUpdateStoreGoods(List<StoreGoodsDTO> storeGoodsList) {
        storeGoodsDAO.updateById(TransferUtils.transfers(storeGoodsList, StoreGoodsDO.class));
    }

    @Override
    public Page<StoreGoodsDTO> page(StoreGoodsQuery query) {
        Page<StoreGoodsDO> page = storeGoodsDAO.selectPage(RepositorySupport.page(query), storeGoodsDAO.getLw(query));
        return TransferUtils.transferPage(page,StoreGoodsDTO.class);
    }

    @Override
    public List<StoreGoodsDTO> queryDistributionsList(StoreGoodsQuery query) {
        return TransferUtils.transfers(storeGoodsDAO.selectList(storeGoodsDAO.getLw(query)), StoreGoodsDTO.class);
    }

    @Override
    public StoreGoodsDTO queryOneDistributions(StoreGoodsQuery query) {
        StoreGoodsDO entity = getOne(storeGoodsDAO, storeGoodsDAO.getLw(query));
        return TransferUtils.transfer(entity, StoreGoodsDTO.class);
    }

    @Override
    public StoreGoodsDTO save(StoreGoodsDTO storeGoods) {
        StoreGoodsDO entity = TransferUtils.transfer(storeGoods, StoreGoodsDO.class);
        entity.preUpdate();
        storeGoodsDAO.insertOrUpdate(entity);
        return TransferUtils.transfer(entity, StoreGoodsDTO.class);
    }

    @Override
    public void batchSave(List<StoreGoodsDTO> storeGoodsList) {
        List<StoreGoodsDO> entities = TransferUtils.transfers(storeGoodsList, StoreGoodsDO.class);
        entities.forEach(StoreGoodsDO::preUpdate);
        storeGoodsDAO.insertOrUpdate(entities);
    }

    @Override
    public int increaseSellNum(Long storeId, Long spuId, int delta) {
        if (storeId == null || spuId == null || delta <= 0) {
            return 0;
        }
        return storeGoodsDAO.update(null, Wrappers.<StoreGoodsDO>lambdaUpdate()
                .eq(StoreGoodsDO::getStoreId, storeId)
                .eq(StoreGoodsDO::getSpuId, spuId)
                .eq(StoreGoodsDO::getDataType, StoreGoodsEnum.Type.SPU)
                .setSql("sell_num = IFNULL(sell_num, 0) + " + delta));
    }

    @Override
    public int increaseSkuSellNum(Long storeId, Long skuId, int delta) {
        if (storeId == null || skuId == null || delta <= 0) {
            return 0;
        }
        return storeGoodsDAO.update(null, Wrappers.<StoreGoodsDO>lambdaUpdate()
                .eq(StoreGoodsDO::getStoreId, storeId)
                .eq(StoreGoodsDO::getSkuId, skuId)
                .eq(StoreGoodsDO::getDataType, StoreGoodsEnum.Type.SKU)
                .setSql("sell_num = IFNULL(sell_num, 0) + " + delta));
    }

    @Override
    public Map<Long, Integer> sumSellNumBySpu(Long channelId, List<Long> spuIds) {
        Map<Long, Integer> sellNumMap = new HashMap<>();
        if (channelId == null || CollUtil.isEmpty(spuIds)) {
            return sellNumMap;
        }
        List<StoreGoodsDO> rows = storeGoodsDAO.selectList(Wrappers.<StoreGoodsDO>lambdaQuery()
                .select(StoreGoodsDO::getSpuId, StoreGoodsDO::getSellNum)
                .eq(StoreGoodsDO::getChannelId, channelId)
                .in(StoreGoodsDO::getSpuId, spuIds)
                .eq(StoreGoodsDO::getDataType, StoreGoodsEnum.Type.SPU));
        for (StoreGoodsDO row : rows) {
            if (row.getSpuId() == null) {
                continue;
            }
            sellNumMap.merge(row.getSpuId(), row.getSellNum() == null ? 0 : row.getSellNum(), Integer::sum);
        }
        return sellNumMap;
    }

    @Override
    public int delGoods(Long goodsId, Long storeId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setStateNot(StoreGoodsEnum.State.LISTED);
        query.setStoreId(storeId);
        query.setGoodsId(goodsId);

        return storeGoodsDAO.delete(storeGoodsDAO.getLw(query));
    }

    @Override
    public Long queryGoodsIdById(Long id, Long channelId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setId(id);
        query.setChannelId(channelId);
        return findOneField(storeGoodsDAO, storeGoodsDAO.getLw(query), StoreGoodsDO::getSpuId);
    }

    @Override
    public void cancelSelected(Long goodsId, Long channelId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setSpuId(goodsId);
        query.setChannelId(channelId);
        // 取消选品 = 逻辑删除该渠道商该商品的全部铺货记录; 上架/销量校验在 domain 层已拦截
        storeGoodsDAO.delete(storeGoodsDAO.getLw(query));
    }

    @Override
    public Long countDeletableGoods(List<Long> uniqueGoodsIdList, Long storeId) {
        if (CollUtil.isEmpty(uniqueGoodsIdList)) {
            return 0L;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);
        query.setStoreId(storeId);
        query.setGoodsIds(uniqueGoodsIdList);

        return storeGoodsDAO.selectCount(storeGoodsDAO.getLw(query));
    }

    @Override
    public List<DistributionCategoryVO> getDistributionGoodsCategory(Long storeId) {
        return storeGoodsDAO.queryDistributionGoodsCategory(storeId);
    }

    @Override
    public Page<StoreGoodsDTO> randomSelectedGoodsPage(DistributionRandomQuery randomPageQuery) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);
        query.setSellPrice(new Money[] {randomPageQuery.getSellPriceL(), randomPageQuery.getSellPriceR()});
        query.setName(randomPageQuery.getGoodsName());
        query.setCategoryIdList(randomPageQuery.getCategoryIdList());
        query.setIsRecommended(randomPageQuery.getIsRecommended());
        Page<StoreGoodsDO> page = storeGoodsDAO.selectPage(RepositorySupport.page(query), storeGoodsDAO.getLw(query));
        return TransferUtils.transferPage(page, StoreGoodsDTO.class);
    }

    @Override
    public List<StoreGoodsDTO> queryDistributionsByIds(Long channelId, List<Long> idList) {
        if (channelId == null || CollUtil.isEmpty(idList)) {
            return new ArrayList<>();
        }
        StoreGoodsQuery goodsQuery = new StoreGoodsQuery();
        goodsQuery.setIdList(idList);
        goodsQuery.setChannelId(channelId);
        return TransferUtils.transfers(storeGoodsDAO.selectList(storeGoodsDAO.getLw(goodsQuery)), StoreGoodsDTO.class);
    }

    @Override
    public void recommendationGoods(Long id) {
        StoreGoodsDO distributionDO = new StoreGoodsDO();
        distributionDO.setId(id);
        distributionDO.setRecommendationTime(LocalDateTime.now());
        storeGoodsDAO.updateById(distributionDO);
    }

    @Override
    public void cancelRecommendationGoods(Long id) {
        if (id == null) {
            return;
        }
        // 走 update wrapper 显式置 null, updateById 会忽略 null 字段
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setId(id);
        BaseLambdaQueryWrapper<StoreGoodsDO> wrapper = storeGoodsDAO.getLw(query);
        storeGoodsDAO.update(null, wrapper.toUpdate()
                .set(StoreGoodsDO::getRecommendationTime, null));
    }

    /**
     * {@inheritDoc}
     *
     * <p>落点口径: 平台门店上架 = 解除平台门店禁售, 置 {@code UNLISTED + NONE}(下架态),
     * 由渠道商自行上架; 不直接置 {@code LISTED}, 避免平台绕过渠道商售价与上架动作</p>
     */
    @Override
    public void platformStoreListed(Long id) {
        StoreGoodsDO distributionDO = new StoreGoodsDO();
        distributionDO.setId(id);
        distributionDO.setState(StoreGoodsEnum.State.UNLISTED);
        distributionDO.setSubState(StoreGoodsEnum.SubState.NONE);
        storeGoodsDAO.updateById(distributionDO);
    }

    @Override
    public void platformStoreUnlisted(Long id) {
        StoreGoodsDO distributionDO = new StoreGoodsDO();
        distributionDO.setId(id);
        distributionDO.setState(StoreGoodsEnum.State.UNLISTED);
        distributionDO.setSubState(StoreGoodsEnum.SubState.PLATFORM_STORE_UNLISTED);
        storeGoodsDAO.updateById(distributionDO);
    }

    @Override
    public List<DistributionGoodsDetailRes> queryRecommendationDistributions() {
        return storeGoodsDAO.queryRandomRecommendationDistributions(RECOMMENDATION_DISTRIBUTION_LIMIT);
    }

    @Override
    public List<DistributionGoodsDetailRes> queryRecommendationStores() {
        return storeGoodsDAO.queryRecommendationStores(RECOMMENDATION_STORE_LIMIT);
    }

    @Override
    public List<Long> queryChannelExistSpuIdList(Long channelId, List<Long> spuIdList) {
        if (channelId == null || CollUtil.isEmpty(spuIdList)) {
            return new ArrayList<>();
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setChannelId(channelId);
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setSpuIdList(spuIdList);
        return listOneField(storeGoodsDAO, storeGoodsDAO.getLw(query), StoreGoodsDO::getSpuId);
    }

    @Override
    public List<StoreGoodsDTO> queryRandomStoreGoods(StoreGoodsQuery query) {
        BaseLambdaQueryWrapper<StoreGoodsDO> wrapper = storeGoodsDAO.getLw(query);
        query.addSortField("RAND()");
        return TransferUtils.transfers(storeGoodsDAO.selectPage(RepositorySupport.page(query), wrapper).getRecords(), StoreGoodsDTO.class);
    }

    @Override
    public StoreGoodsDTO detail(StoreGoodsQuery query) {
        return TransferUtils.transfer(getOne(storeGoodsDAO, storeGoodsDAO.getLw(query)), StoreGoodsDTO.class);
    }

    @Override
    public StoreGoodsDTO findById(Long id) {
        return TransferUtils.transfer(storeGoodsDAO.selectById(id), StoreGoodsDTO.class);
    }

}
