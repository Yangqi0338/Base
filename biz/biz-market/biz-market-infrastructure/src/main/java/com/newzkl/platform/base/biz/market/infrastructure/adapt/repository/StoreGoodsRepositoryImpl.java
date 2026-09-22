package com.newzkl.platform.base.biz.market.infrastructure.adapt.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.domain.adapt.repository.StoreGoodsRepository;
import com.newzkl.platform.base.biz.market.infrastructure.dao.StoreGoodsDAO;
import com.newzkl.platform.base.biz.market.infrastructure.entity.StoreGoodsDO;
import com.newzkl.platform.base.biz.market.model.dto.distribution.ChannelGoodsRecordDTO;
import com.newzkl.platform.base.biz.market.model.dto.distribution.StoreGoodsDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.goods.StoreGoodsEnum;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionsPageQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionsQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.StoreGoodsQuery;
import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsListRes;
import com.newzkl.platform.base.biz.market.model.rpc.distribution.DistributionRandomRPCVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionCategoryVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionGoodsInfoVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionGoodsListOPVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionRandomVO;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.apache.commons.collections4.CollectionUtils;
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

    @Override
    public int update(StoreGoodsDTO dto, StoreGoodsQuery query) {
        return storeGoodsDAO.update(TransferUtils.transfer(dto, StoreGoodsDO.class), storeGoodsDAO.getLw(query));
    }

    @Override
    public void batchUpdateDistributions(List<StoreGoodsDTO> storeGoodsList) {
        storeGoodsDAO.updateById(TransferUtils.transfers(storeGoodsList, StoreGoodsDO.class));
    }

    @Override
    public Page<DistributionGoodsListRes> queryDistributionsChannel(DistributionsQuery req) {
        translateSort(req);
        return storeGoodsDAO.queryDistributionsChannel(RepositorySupport.page(req), req);
    }

    @Override
    public Page<DistributionGoodsListOPVO> queryDistributionsOverallPlatform(DistributionsPageQuery query) {
        return storeGoodsDAO.queryDistributionsOverallPlatform(RepositorySupport.page(query), query);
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
    public List<Long> getSpuIdsBySkuId(Long skuId) {
        StoreGoodsQuery storeGoodsQuery = new StoreGoodsQuery();
        storeGoodsQuery.setSkuId(skuId);
        return listOneField(storeGoodsDAO, storeGoodsDAO.getLw(storeGoodsQuery),StoreGoodsDO::getSpuId);
    }

    @Override
    public DistributionGoodsInfoVO queryGoodsDistribution(Long goodsId, boolean proprietary, Long channelId) {
        return storeGoodsDAO.queryGoodsDistribution(goodsId, proprietary, channelId);
    }

    @Override
    public List<DistributionGoodsInfoVO> queryGoodsDistributionSku(Long goodsId) {
        return storeGoodsDAO.queryGoodsDistributionSku(goodsId);
    }

    @Override
    public void batchSave(List<StoreGoodsDTO> storeGoodsList) {
        storeGoodsDAO.insert(TransferUtils.transfers(storeGoodsList, StoreGoodsDO.class));
    }

    @Override
    public void delGoods(Long goodsId, Long storeId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setStateList(List.of(StoreGoodsEnum.State.UNLISTED, StoreGoodsEnum.State.PENDING_LISTING));
        query.setStoreId(storeId);
        query.setGoodsId(goodsId);
        query.setSellNum(0);

        storeGoodsDAO.delete(storeGoodsDAO.getLw(query));
    }

    @Override
    public Long queryGoodsIdById(Long id, Long channelId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setId(id);
        query.setChannelId(channelId);
        return findOneField(storeGoodsDAO, storeGoodsDAO.getLw(query), StoreGoodsDO::getGoodsId);
    }

    @Override
    public void cancelSelected(Long goodsId, Long channelId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setGoodsId(goodsId);
        query.setChannelId(channelId);
        // 取消选品 = 逻辑删除该渠道商该商品的全部铺货记录(SPU+SKU), 无状态与销量限制
        storeGoodsDAO.delete(storeGoodsDAO.getLw(query));
    }

    @Override
    public Long countDeletableGoods(List<Long> uniqueGoodsIdList, Long storeId) {
        if (CollectionUtils.isEmpty(uniqueGoodsIdList)) {
            return 0L;
        }
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setDataType(StoreGoodsEnum.Type.SPU);
        query.setStateList(List.of(StoreGoodsEnum.State.UNLISTED, StoreGoodsEnum.State.PENDING_LISTING));
        query.setStoreId(storeId);
        query.setGoodsIds(uniqueGoodsIdList);
        query.setSellNum(0);
        // 对齐 new-scm countDeletableGoods: 仅统计 data_type=0 且符合删除条件的商品级记录数
        return storeGoodsDAO.selectCount(storeGoodsDAO.getLw(query));
    }

    @Override
    public List<DistributionCategoryVO> getDistributionGoodsCategory(Long storeId) {
        return storeGoodsDAO.queryDistributionGoodsCategory(storeId);
    }

    @Override
    public Page<DistributionRandomVO> randomSelectedGoodsPage(DistributionRandomPageQuery query) {
        return storeGoodsDAO.randomSelectedGoodsPage(RepositorySupport.page(query), query);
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
        // 走 update wrapper 显式置 null, updateById 会忽略 null 字段
        storeGoodsDAO.update(
                new LambdaUpdateWrapper<StoreGoodsDO>()
                        .eq(StoreGoodsDO::getId, id)
                        .set(StoreGoodsDO::getRecommendationTime, null)
        );
    }

    @Override
    public void platformStoreListed(Long id) {
        StoreGoodsDO distributionDO = new StoreGoodsDO();
        distributionDO.setId(id);
        distributionDO.setGoodsState(StoreGoodsEnum.State.LISTED);
        storeGoodsDAO.updateById(distributionDO);
    }

    @Override
    public void platformStoreUnlisted(Long id) {
        StoreGoodsDO distributionDO = new StoreGoodsDO();
        distributionDO.setId(id);
        distributionDO.setGoodsState(StoreGoodsEnum.State.PLATFORM_STORE_UNLISTED);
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
        if (channelId == null || CollectionUtils.isEmpty(goodsIds)) {
            return new ArrayList<>();
        }
        return storeGoodsDAO.selectList(
                new LambdaQueryWrapper<StoreGoodsDO>()
                        .select(StoreGoodsDO::getGoodsId)
                        .eq(StoreGoodsDO::getChannelId, channelId)
                        .eq(StoreGoodsDO::getDataType, StoreGoodsEnum.Type.SPU)
                        .in(StoreGoodsDO::getGoodsId, goodsIds)
        ).stream().map(StoreGoodsDO::getGoodsId).distinct().collect(Collectors.toList());
    }

    @Override
    public void alterChannelGoodsSellPrice(Long goodsId, Long channelId, Long storeId, Money sellPrice) {
        storeGoodsDAO.update(
                new LambdaUpdateWrapper<StoreGoodsDO>()
                        .eq(StoreGoodsDO::getGoodsId, goodsId)
                        .eq(channelId != null, StoreGoodsDO::getChannelId, channelId)
                        .eq(storeId != null, StoreGoodsDO::getStoreId, storeId)
                        .set(StoreGoodsDO::getSellPrice, sellPrice)
        );
    }

    @Override
    public void alterChannelSkuSellPrice(Long skuId, Long channelId, Long storeId, Money sellPrice) {
        storeGoodsDAO.update(
                new LambdaUpdateWrapper<StoreGoodsDO>()
                        .eq(StoreGoodsDO::getSkuId, skuId)
                        .eq(channelId != null, StoreGoodsDO::getChannelId, channelId)
                        .eq(storeId != null, StoreGoodsDO::getStoreId, storeId)
                        .set(StoreGoodsDO::getSellPrice, sellPrice)
        );
    }

    @Override
    public void increaseSellNum(Long id, Integer num) {
        storeGoodsDAO.update(
                new LambdaUpdateWrapper<StoreGoodsDO>()
                        .eq(StoreGoodsDO::getId, id)
                        .setIncrBy(StoreGoodsDO::getSellNum , num)
        );
    }

    @Override
    public Map<Long, List<DistributionRandomRPCVO>> queryRandomDistributionByStoreIdList(
            List<Long> storeIdList, Integer limitNum) {
        if (CollectionUtils.isEmpty(storeIdList)) {
            return new HashMap<>();
        }
        List<DistributionRandomRPCVO> list =
                storeGoodsDAO.queryRandomDistributionByStoreIdList(storeIdList, limitNum);
        if (CollectionUtils.isEmpty(list)) {
            return new HashMap<>();
        }
        return list.stream()
                .filter(item -> item.getStoreId() != null)
                .collect(Collectors.groupingBy(DistributionRandomRPCVO::getStoreId));
    }

    @Override
    public List<StoreGoodsDTO> getByIds(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return new ArrayList<>();
        }
        return TransferUtils.transfers(storeGoodsDAO.selectByIds(ids), StoreGoodsDTO.class);
    }

    @Override
    public List<Long> queryListedSpuIds(List<Long> spuIds) {
        if (CollectionUtils.isEmpty(spuIds)) {
            return new ArrayList<>();
        }
        return storeGoodsDAO.queryListedSpuIds(spuIds);
    }

    @Override
    public List<ChannelGoodsRecordDTO> queryListedRecords(List<Long> spuIds, Integer limit) {
        if (CollectionUtils.isEmpty(spuIds)) {
            return new ArrayList<>();
        }
        return storeGoodsDAO.queryListedRecords(spuIds, limit);
    }

    @Override
    public List<Long> pageGoodsIdsWithDistribution(Long lastGoodsId, Integer size) {
        return storeGoodsDAO.pageGoodsIdsWithDistribution(lastGoodsId, size);
    }

    /**
     * 将前端传入的业务排序 code 翻译为真实排序片段
     *
     * <p>真实字段映射内包在 {@link StoreGoodsDAO.SortFieldEnum}, model 层不再暴露
     * SQL 片段; 翻译结果直接覆盖 query.sortField, 交 XML 的 {@code ${query.sortSQL}} 消费。</p>
     *
     * @param query 铺货查询
     */
    private void translateSort(DistributionsQuery query) {
        List<String> sortFields = query.getSortField();
        if (CollectionUtils.isEmpty(sortFields)) {
            return;
        }
        List<String> translated = sortFields.stream()
                .map(StoreGoodsDAO.SortFieldEnum::translateSort)
                .toList();
        sortFields.clear();
        sortFields.addAll(translated);
    }

    /**
     * 按渠道商与门店范围查铺货id
     *
     * @param spuId     spuId
     * @param skuId     skuId
     * @param storeId   门店id, 为空则不参与过滤
     * @return 铺货id, 不存在时返回 null
     */
    @Override
    public Long queryChannelGoodsIsExist(Long spuId, Long skuId, Long storeId) {
        StoreGoodsQuery query = new StoreGoodsQuery();
        query.setStoreId(storeId);
        query.setSpuId(spuId);
        query.setSkuId(skuId);
        query.setDataType(skuId == null ? StoreGoodsEnum.Type.SKU : StoreGoodsEnum.Type.SPU);
        return getId(storeGoodsDAO, storeGoodsDAO.getLw(query));
    }

}
