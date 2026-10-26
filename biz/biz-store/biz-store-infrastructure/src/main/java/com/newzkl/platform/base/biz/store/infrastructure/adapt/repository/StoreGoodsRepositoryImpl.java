package com.newzkl.platform.base.biz.store.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreGoodsDAO;
import com.newzkl.platform.base.biz.store.infrastructure.dao.StoreDAO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreGoodsDO;
import com.newzkl.platform.base.biz.store.infrastructure.entity.StoreDO;
import com.newzkl.platform.base.biz.store.model.dto.StoreGoodsDTO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.biz.store.model.query.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.store.model.query.StoreGoodsQuery;
import com.newzkl.platform.base.biz.store.model.res.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.store.model.vo.DistributionCategoryVO;
import com.newzkl.platform.base.biz.store.model.vo.DistributionRandomVO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import cn.hutool.core.collection.CollUtil;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * {@code DistributionRepository} 实现
 *
 * <p>照 {@code MarketRepositoryImpl} 风格: store_goods 单表读写用 MyBatis-Plus
 * 条件组装, 跨表(铺货 JOIN 商品/门店)的查询委派给 {@code StoreGoodsDAO}
 * 已声明的同签名自定义方法。</p>
 *
 * <p>说明: 委派给 DAO 自定义方法的查询依赖 MyBatis 语句绑定, 未绑定时由 MyBatis 抛
 * Invalid bound statement, 不会静默成功。</p>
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

    /**
     * 推荐铺货取数条数, 对齐 new-scm {@code queryRandomRecommendationDistributions(10)}
     */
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
        // 商品级行由领域层预生成主键(与 goods_id 同值), preInsert 会清空 id, 需保留
        Long presetId = entity.getId();
        entity.preInsert();
        if (presetId != null) {
            entity.setId(presetId);
        }
        storeGoodsDAO.insert(entity);
        return TransferUtils.transfer(entity, StoreGoodsDTO.class);
    }

    @Override
    public void batchSave(List<StoreGoodsDTO> storeGoodsList) {
        List<StoreGoodsDO> entities = TransferUtils.transfers(storeGoodsList, StoreGoodsDO.class);
        entities.forEach(StoreGoodsDO::preInsert);
        storeGoodsDAO.insert(entities);
    }

    @Override
    public void delGoods(Long goodsId, Long storeId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setStateList(List.of(StoreGoodsEnum.State.UNLISTED, StoreGoodsEnum.State.PENDING_LISTING));
        query.setStoreId(storeId);
        // 入参商品ID 为 spu.id; 规格行 goods_id 已是父行主键, 按 spu_id 删整组
        query.setSpuId(goodsId);
        query.setSellNum(0);

        storeGoodsDAO.delete(storeGoodsDAO.getLw(query));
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
        // 入参商品ID 为 spu.id; 规格行 goods_id 已是父行主键, 按 spu_id 删整组
        query.setSpuId(goodsId);
        query.setChannelId(channelId);
        // 取消选品 = 逻辑删除该渠道商该商品的全部铺货记录(SPU+SKU); 上架/销量校验在 domain 层已拦截
        storeGoodsDAO.delete(storeGoodsDAO.getLw(query));
    }

    @Override
    public Long countDeletableGoods(List<Long> uniqueGoodsIdList, Long storeId) {
        if (CollUtil.isEmpty(uniqueGoodsIdList)) {
            return 0L;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setStateList(List.of(StoreGoodsEnum.State.UNLISTED, StoreGoodsEnum.State.PENDING_LISTING));
        query.setStoreId(storeId);
        // 入参商品ID 为 spu.id; 商品级行 goods_id 已是自身铺货主键, 按 spu_id 过滤
        query.setSpuIdList(uniqueGoodsIdList);
        query.setSellNum(0);
        // 对齐 new-scm countDeletableGoods: 仅统计 data_type=0 且符合删除条件的商品级记录数
        return storeGoodsDAO.selectCount(storeGoodsDAO.getLw(query));
    }

    @Override
    public List<DistributionCategoryVO> getDistributionGoodsCategory(Long storeId) {
        return storeGoodsDAO.queryDistributionGoodsCategory(storeId);
    }

    @Override
    public Page<StoreGoodsDTO> randomSelectedGoodsPage(DistributionRandomPageQuery randomPageQuery) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setState(StoreGoodsEnum.State.LISTED);
        query.setSellPrice(new Money[] {randomPageQuery.getSellPriceL(), randomPageQuery.getSellPriceR()});
        query.setName(randomPageQuery.getGoodsName());
        query.setCategoryId(randomPageQuery.getCategoryId());
        query.setIsRecommended(randomPageQuery.getIsRecommended());
        Page<StoreGoodsDO> page = storeGoodsDAO.selectPage(RepositorySupport.page(query), storeGoodsDAO.getLw(query));
        return TransferUtils.transferPage(page, StoreGoodsDTO.class);
    }

    @Override
    public List<StoreGoodsDTO> queryDistributionsByIds(Long channelId, List<Long> idList) {
        if (channelId == null || CollUtil.isEmpty(idList)) {
            return new ArrayList<>();
        }
        return TransferUtils.transfers(storeGoodsDAO.queryDistributionsByIds(channelId, idList), StoreGoodsDTO.class);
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
     * <p>落点口径: 平台门店上架 = 解除平台门店禁售, 置 {@code UNLISTED}(下架态),
     * 由渠道商自行上架; 不直接置 {@code LISTED}, 避免平台绕过渠道商售价与上架动作</p>
     */
    @Override
    public void platformStoreListed(Long id) {
        StoreGoodsDO distributionDO = new StoreGoodsDO();
        distributionDO.setId(id);
        distributionDO.setState(StoreGoodsEnum.State.UNLISTED);
        storeGoodsDAO.updateById(distributionDO);
    }

    @Override
    public void platformStoreUnlisted(Long id) {
        StoreGoodsDO distributionDO = new StoreGoodsDO();
        distributionDO.setId(id);
        distributionDO.setState(StoreGoodsEnum.State.PLATFORM_STORE_UNLISTED);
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
    public List<Long> queryChannelExistGoodsIds(Long channelId, List<Long> goodsIds) {
        if (channelId == null || CollUtil.isEmpty(goodsIds)) {
            return new ArrayList<>();
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setChannelId(channelId);
        query.setDataType(StoreGoodsEnum.Type.SPU);
        // 入参为 spu.id; 回参同样取 spu_id, 不能再用 goods_id(商品级行已改为自身主键)
        query.setSpuIdList(goodsIds);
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

}
