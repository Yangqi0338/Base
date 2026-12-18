package com.newzkl.platform.base.biz.market.domain.adapt.api;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.market.model.query.relation.MarketGoodsQuery;
import com.newzkl.platform.base.common.ddd.facade.ApiSkuVO;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.model.vo.DisplayTagVO;
import com.newzkl.platform.base.common.ddd.model.vo.FreightTemplateInfo;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 商品出站端口（market 调用 goods）
 *
 * @author KC
 */
public interface GoodsApi {

    /**
     * 查询单个 SPU
     */
    ApiSpuVO spu(Long goodsId);

    /**
     * 查询 SPU 下的 SKU 列表
     */
    List<ApiSkuVO> skuList(Long goodsId);

    /**
     * 按主键批量查询 SPU, 返回当前登录数据范围
     */
    List<ApiSpuVO> spuListByIds(List<Long> goodsIdList);

    /**
     * 按 SPU 集批量查询 SKU
     *
     * @param goodsIdList SPU ID 集
     * @return SKU 列表 (含 stock 库存)
     */
    List<ApiSkuVO> skuListBySpuIds(List<Long> goodsIdList);

    /**
     * 按条件查询 SPU 列表（分页）
     *
     * @param spuQuery 查询条件（分页、名称过滤等）
     * @return SPU 列表
     */
    Page<ApiSpuVO> spuSalePage(MarketGoodsQuery spuQuery);

    /**
     * 查询已通过平台审核的 SPU ID 子集
     *
     * @param spuIds SPU ID 列表
     * @return 已平台审核的 SPU ID
     */
    Set<Long> platformAuditedSpuIds(List<Long> spuIds);

    /**
     * 批量查询商品运费模板
     *
     * @param templateIds 运费模板 ID 列表
     * @return 按模板 ID 索引的运费模板
     */
    Map<Long, FreightTemplateInfo> freightTemplates(List<Long> templateIds);

    /**
     * 按身份口径批量查商品可见标签
     *
     * @param spuIds SPU ID 集, 空集不触发 IO 返回空映射
     * @param identityCode 查看者身份编码, 可空 (空由标签策略默认口径决定)
     * @return SPU ID → 可见标签列表, 查无标签的 SPU 不在映射中
     */
    Map<Long, List<DisplayTagVO>> tagsByIds(List<Long> spuIds, Long identityCode);
}
