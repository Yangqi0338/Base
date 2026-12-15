package com.newzkl.platform.base.biz.market.domain.market;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.query.market.MarketQuery;
import com.newzkl.platform.base.biz.market.model.req.market.BindMarketListReq;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketGoodsRes;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketVO;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketRelationVO;
import com.newzkl.platform.base.biz.market.model.vo.market.MarketRes;
import com.newzkl.platform.base.common.ddd.facade.MarketRpcVO;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;

import java.util.List;

public interface MarketDomain {

    /**
     * 获取绑定市场列表
     */
    Page<BindMarketGoodsRes> queryMarketGoods(AppBindMarketGoodsQuery query);

    /**
     * 查询市场列表
     */
    Page<MarketRes> queryMarketList(MarketQuery query);

    /**
     * 查询市场
     */
    MarketRes queryMarket(Long marketId);

    /**
     * 手工保存市场，带主键时编辑已有市场
     */
    void saveMarket(MarketDTO marketDTO);

    /**
     * 租户初始化时创建专属市场并绑定其渠道账号
     *
     * @param market 待创建的市场，不允许指定主键
     * @param channelId 租户渠道账号 ID
     * @return 新建市场 ID
     */
    Long createExclusiveMarket(MarketDTO market, Long channelId);

    /**
     * 修改市场
     */
    void updateMarket(MarketDTO marketDTO);

    /**
     * 移动APP渠道商绑定交易市场
     */
    Long appChannelBindMarket(ClientBindMarketReq req);

    /**
     * 查询市场当前供应商关系
     *
     * @param marketId 市场ID
     * @return 当前供应商关系列表
     */
    List<MarketChannelRelationDTO> queryMarketSuppliers(Long marketId);

    /**
     * 创建市场供应商关系
     *
     * @param relation 供应商关系
     */
    void createMarketSupplier(MarketChannelRelationDTO relation);

    /**
     * 解除指定供应商与市场的绑定
     *
     * @param marketId 市场 ID
     * @param supplierIds 要解绑的供应商账号 ID
     */
    void removeMarketSuppliers(Long marketId, List<Long> supplierIds);

    /**
     * 查询供应商当前全部市场关系
     *
     * @param supplierId 供应商账号ID
     * @return 市场供应商关系列表
     */
    List<MarketChannelRelationDTO> querySupplierMarkets(Long supplierId);

    /**
     * 查询用户绑定市场列表
     */
    List<BindMarketVO> queryBindMarket(BindMarketListReq req);

    /**
     * 查询市场绑定用户列表
     */
    List<MarketRelationVO> queryMarketUser(MarketRelationQuery query);

    void alterMarketData(UpdateMarketDataReq req);

    /**
     * 按订单商品行累加归属市场销量
     *
     * <p>按 spuId 聚合数量, 经 MARKET_GOODS 关系扇出到每个归属市场, 只增不减; 退款不处理</p>
     *
     * @param skuOrderList 订单商品行
     */
    void increaseSellNum(List<SkuOrderMessageVO> skuOrderList);

    /**
     * 查询账号绑定的渠道市场列表
     */
    List<MarketRpcVO> queryAccountBindMarket(Long accountId);

    /**
     * 查询渠道当前租户的专属市场 ID
     *
     * @param channelId 渠道账号 ID
     * @return 专属市场 ID，不存在返回 null
     */
    Long queryExclusiveMarketId(Long channelId);

    /**
     * 判断专属市场是否已存在 SPU 关系
     *
     * @param marketId 市场 ID
     * @param spuId    SPU ID
     * @return true=已存在
     */
    boolean existsMarketGoods(Long marketId, Long spuId);

    /**
     * 创建市场商品关系
     *
     * @param marketId 市场 ID
     * @param spuId    SPU ID
     */
    void createMarketGoods(Long marketId, Long spuId);
}
