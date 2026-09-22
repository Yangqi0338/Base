package com.newzkl.platform.base.biz.market.infrastructure.dao;

import cn.hutool.core.util.NumberUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.infrastructure.entity.StoreGoodsDO;
import com.newzkl.platform.base.biz.market.model.dto.distribution.ChannelGoodsRecordDTO;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionRandomPageQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionsPageQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.DistributionsQuery;
import com.newzkl.platform.base.biz.market.model.query.distribution.StoreGoodsQuery;
import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsDetailRes;
import com.newzkl.platform.base.biz.market.model.res.distribution.DistributionGoodsListRes;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionCategoryVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionGoodsInfoVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionGoodsListOPVO;
import com.newzkl.platform.base.biz.market.model.vo.market.DistributionRandomVO;
import com.newzkl.platform.base.biz.market.model.rpc.distribution.DistributionRandomRPCVO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;

/**
 * StoreGoodsDAO继承基类
 */
@Mapper
@Repository
public interface StoreGoodsDAO extends BaseMapper<StoreGoodsDO> {

    List<Long> idByQuery(@Param("query") DistributionsQuery query);

    /**
     * 查询铺货列表-渠道商
     */
    Page<DistributionGoodsListRes> queryDistributionsChannel(Page<?> page, @Param("query") DistributionsQuery req);

    /**
     * 查询铺货列表-总平台
     */
    Page<DistributionGoodsListOPVO> queryDistributionsOverallPlatform(Page<?> page, @Param("query") DistributionsPageQuery query);

    /**
     * 查询铺货商品信息
     */
    DistributionGoodsInfoVO queryGoodsDistribution(@Param("goodsId") Long goodsId, @Param("proprietary") boolean proprietary, @Param("channelId")Long channelId);

    /**
     * 查询铺货商品sku信息
     */
    List<DistributionGoodsInfoVO> queryGoodsDistributionSku(@Param("goodsId") Long goodsId);

    /**
     * 查询门店铺货商品的分类列表
     */
    List<DistributionCategoryVO> queryDistributionGoodsCategory(@Param("storeId") Long storeId);

    /**
     * 铺货列表随机分页查询
     */
    Page<DistributionRandomVO> randomSelectedGoodsPage(Page<?> page, @Param("query")DistributionRandomPageQuery query);

    /**
     * 随机查询推荐商品列表
     * @param limitNum 限制数量
     * @return 推荐商品列表
     */
    List<DistributionGoodsDetailRes> queryRandomRecommendationDistributions(@Param("limitNum") Integer limitNum);

    /**
     * 查询推荐门店列表（每个门店销量最好的商品，按销量排序）
     * @param limitNum 限制数量
     * @return 推荐门店列表
     */
    List<DistributionGoodsDetailRes> queryRecommendationStores(@Param("limitNum") Integer limitNum);

    /**
     * 根据门店ID列表随机查询铺货信息
     */
    List<DistributionRandomRPCVO> queryRandomDistributionByStoreIdList(@Param("storeIdList") List<Long> storeIdList, @Param("limitNum") Integer limitNum);

    /**
     * 批量查询处于已上架状态的商品 ID
     *
     * @param spuIds 商品 ID 列表
     * @return 已上架的商品 ID
     */
    List<Long> queryListedSpuIds(@Param("spuIds") List<Long> spuIds);

    /**
     * 批量查询已上架铺货记录明细
     *
     * @param spuIds 商品 ID 列表
     * @param limit  返回条数上限
     * @return 铺货记录明细
     */
    List<ChannelGoodsRecordDTO> queryListedRecords(@Param("spuIds") List<Long> spuIds, @Param("limit") Integer limit);

    /**
     * 游标分页取有铺货记录的商品 ID
     *
     * @param lastGoodsId 上一页最后一个商品 ID
     * @param size        单页条数
     * @return 商品 ID 列表
     */
    List<Long> pageGoodsIdsWithDistribution(@Param("lastGoodsId") Long lastGoodsId, @Param("size") Integer size);

    /**
     * 构建 StoreGoods 查询条件的 QueryWrapper
     */
    default BaseLambdaQueryWrapper<StoreGoodsDO> getLw(StoreGoodsQuery query) {
        return new BaseLambdaQueryWrapper<StoreGoodsDO>()
                .notEmptyIn(StoreGoodsDO::getGoodsState, query.getStateList())
                .notNullNe(StoreGoodsDO::getGoodsState, query.getStateNot())
//                .jsonLike(StoreGoodsDO::getGoodsInfo, Store, query.getGoodsName())
                .notEmptyIn(StoreGoodsDO::getGoodsId, query.getGoodsIds())
                .notEmptyEq(StoreGoodsDO::getSpuId, query.getSpuId())
                .notEmptyIn(StoreGoodsDO::getStoreId, query.getStoreIds())
                .notEmptyEq(StoreGoodsDO::getSkuId, query.getSkuId())
                .notEmptyEq(StoreGoodsDO::getChannelId, query.getChannelId())
                .notEmptyEq(StoreGoodsDO::getDataType, query.getDataType())
                .between(StoreGoodsDO::getSellPrice, query.getSellPriceL(), query.getSellPriceR())
                .between(StoreGoodsDO::getUpTime, query.getUpTimeL(), query.getUpTimeR())
                .notEmptyEq(StoreGoodsDO::getSellNum, query.getSellNum())
                ;
    }

    /**
     * 铺货列表排序字段（内包于 infra 层, 不向 model/前端暴露真实 SQL 片段）
     *
     * <p>前端仅传业务 code ({@code sortField}), 仓储层经 {@link #translateSort(String)} 翻译为
     * 真实排序片段后再交 XML 的 {@code ${query.sortSQL}} 消费。</p>
     */
    @AllArgsConstructor
    @Getter
    enum SortFieldEnum {
        DEFAULT(0, "sd.id"),
        UP_TIME(1, "sd.up_time IS NULL, sd.up_time"),
        SELL_AMOUNT(2, "(sd.sell_num * sell_price)"),
        SELL_NUM(3, "sd.sell_num"),
        ;

        private final Integer code;
        private final String field;

        /**
         * 业务排序 code 翻译为真实排序片段, 非数字(已是字段名)原样返回
         *
         * @param input 业务 code 或字段名
         * @return 真实排序片段
         */
        public static String translateSort(String input) {
            if (!NumberUtil.isNumber(input)) {
                return input;
            }
            int code = Integer.parseInt(input);
            return Arrays.stream(values())
                    .filter(item -> item.code.equals(code))
                    .map(SortFieldEnum::getField)
                    .findFirst()
                    .orElse(input);
        }
    }
}