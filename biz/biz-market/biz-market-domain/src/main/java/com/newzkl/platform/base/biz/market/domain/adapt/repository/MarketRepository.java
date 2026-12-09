package com.newzkl.platform.base.biz.market.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketChannelRelationDTO;
import com.newzkl.platform.base.biz.market.model.dto.market.MarketDTO;
import com.newzkl.platform.base.biz.market.model.dto.relation.MarketRelationQuery;
import com.newzkl.platform.base.biz.market.model.query.market.AppBindMarketGoodsQuery;
import com.newzkl.platform.base.biz.market.model.query.market.MarketQuery;
import com.newzkl.platform.base.biz.market.model.req.market.ClientBindMarketReq;
import com.newzkl.platform.base.biz.market.model.req.market.UpdateMarketDataReq;
import com.newzkl.platform.base.biz.market.model.vo.market.BindMarketGoodsRes;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 市场仓储端口: 每个方法只对应一个 DAO 操作, 出参为单表 DTO; 跨表聚合与对外视图组装由 domain 承担
 *
 * @author KC
 */
public interface MarketRepository {

    Page<BindMarketGoodsRes> queryMarketGoods(AppBindMarketGoodsQuery query);

    /**
     * 市场分页
     *
     * @param query 市场查询条件
     * @return 市场 DTO 分页; 无数据返回空分页
     */
    Page<MarketDTO> queryMarketList(MarketQuery query);

    /**
     * 按 SPU 查询归属市场
     *
     * @param spuIds SPU 主键集合
     * @return SPU 主键 → 归属市场主键列表; 无关系返回空 Map
     */
    Map<Long, List<Long>> marketIdsBySpuIds(Collection<Long> spuIds);

    /**
     * 按主键查市场
     *
     * @param marketId 市场主键
     * @return 市场 DTO; 不存在返回 null, 由 domain 判空快速失败
     */
    MarketDTO queryMarket(Long marketId);

    void saveMarket(MarketDTO marketDTO);

    void updateMarket(MarketDTO marketDTO);

    /**
     * 市场关系列表(单表全量, 含渠道商绑定关系)
     *
     * <p>【NOTE】条件与排序口径完全由 {@link MarketRelationQuery} 表达
     * ({@code idSortEnabled} 关闭默认 id 排序, {@code timeSort} 控制方向);
     * 需要按账号反查已绑市场、或按市场列出绑定用户均复用本方法, 展示层组装不落仓储。</p>
     *
     * @param query 关系查询条件
     * @return 绑定关系 DTO 列表; 无数据返回空列表
     */
    List<MarketChannelRelationDTO> bindList(MarketRelationQuery query);

    MarketChannelRelationDTO queryAccountIsBindMarket(ClientBindMarketReq req);

    /**
     * 按主键查绑定行
     *
     * @param id 绑定 id
     * @return 绑定行, 不存在返回 null
     */
    MarketChannelRelationDTO queryMarketBind(Long id);

    /**
     * 更新绑定附属信息
     *
     * <p>仅更新 {@code expand} 内非 null 的字段, 其余 key 由 JSON 补丁合并保留; 入参其余字段不落库。</p>
     *
     * @param marketChannelRelationDTO 绑定 DTO, 需带 id
     */
    void updateMarketBind(MarketChannelRelationDTO marketChannelRelationDTO);

    void createMarketBind(MarketChannelRelationDTO marketChannelRelationDTO);

    /**
     * 创建市场供应商关系
     *
     * @param relation 供应商关系，userId 为供应商账号ID
     */
    void createMarketSupplier(MarketChannelRelationDTO relation);

    /**
     * 按租户 ID 查询专属市场 ID
     *
     * @param tenantId 租户 ID
     * @return 市场 ID，不存在返回 null
     */
    Long queryExclusiveMarketIdByTenantId(Long tenantId);

    /**
     * 判断市场商品关系是否存在
     *
     * @param marketId 市场 ID
     * @param spuId    SPU ID
     * @return true=存在
     */
    boolean existsMarketGoods(Long marketId, Long spuId);

    /**
     * 创建市场商品关系
     *
     * @param marketId 市场 ID
     * @param spuId    SPU ID
     */
    void createMarketGoods(Long marketId, Long spuId);

    /**
     * 解除指定供应商与市场的绑定
     *
     * @param marketId 市场 ID
     * @param supplierIds 要删除绑定的账号 ID
     */
    void removeMarketSuppliers(Long marketId, List<Long> supplierIds);

    void alterMarketData(UpdateMarketDataReq req);

}
