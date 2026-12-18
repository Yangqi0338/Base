package com.newzkl.platform.base.biz.goods.domain.spu.repository;

import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum.PlatformTypeEnum;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
* spu
* @author fang
*/
public interface SpuRepository {

    /**
     * spu保存
     */
    Long spuSave(SpuDTO spu);

    /**
     * spu实体
     */
    default SpuDTO detail(Long id) {
        SpuQuery spuQuery = new SpuQuery();
        spuQuery.setId(id);
        return detail(spuQuery);
    }

    /**
     * spu修改
     */
    int spuUpdate(SpuDTO spu);

    /**
     * 原子累加 SPU 真实销量
     *
     * <p>只增不减, 退款不处理; {@code delta <= 0} 不执行</p>
     *
     * @param spuId SPU 主键
     * @param delta 本次累加数量
     * @return 命中行数
     */
    int increaseSellNum(Long spuId, int delta);

    /**
     * 按期望审核态条件更新 SPU (CAS)
     *
     * <p>用于审核态流转 (提交/通过/拒绝/终止) 的乐观状态跃迁: 仅当库中当前
     * {@code audit_state} 命中 {@code expectAuditStateList} 时写入, 否则返回 0。
     * 普通 {@code updateById} 在值相同时也返回 1 (MySQL 默认按匹配行计数), 不能用来
     * 拦截重复提交/重复审核</p>
     *
     * @param spu                    待更新字段 (id 必填; null 字段不更新)
     * @param expectAuditStateList   期望的当前审核态集合 (非空)
     * @param clearLastRefuseReason  是否同时清空上一次拒绝原因 (通过时置空, 避免语义残留)
     * @return 受影响行数, 0 表示审核态已被其他请求流转
     */
    int spuAuditStateEdit(SpuDTO spu, List<AuditEnum.State> expectAuditStateList, boolean clearLastRefuseReason);

    /**
     * 按商品类型条件更新采购价与派生字段 (CAS)
     *
     * <p>仅当库中商品未删除且 {@code channel_type = SELECTION} 时写入；不再以上下架状态
     * 作为命中条件。用于平台改价与并发修改商品类型之间的原子拦截。</p>
     *
     * @param spu 待更新字段 (id、salePrice、expand)
     * @return 受影响行数, 0 表示商品类型已不满足或商品不存在
     */
    int spuPurchasePriceEdit(SpuDTO spu);

    /**
     * spu批量删除
     */
    void deleteByQuery(SpuQuery spuQuery);

    /**
     * spu查询
     */
    SpuDTO detail(SpuQuery spuQuery);

    /**
     * spu批量查询
     */
    List<SpuDTO> listSelect(SpuQuery spuQuery);

    /**
     * 游标分页查询审核通过的商品 ID（供无登录态的系统调用方遍历商品池）
     *
     * @param lastSpuId 上一页最后一个商品 ID，首页传 0
     * @param size      单页条数，超过 200 按 200 处理
     * @return 商品 ID 列表，无更多数据返回空列表
     */
    List<Long> pageSuccAuditSpuIds(Long lastSpuId, Integer size);

    /**
     * spu分页查询
     */
    Page<SpuDTO> querySpuPage(SpuQuery spuQuery);

    /**
     * 按条件统计 SPU 数量
     *
     * @param spuQuery SPU 查询条件
     * @return SPU 数量
     */
    long countSpu(SpuQuery spuQuery);

    /**
     * 按账号分组统计全部 SPU 的销售状态数量
     *
     * @param accountId 供应商账号
     * @return 状态到数量的映射，无数据返回空映射
     */
    Map<SpuEnum.State, Long> stateCountMap(Long accountId);

    /**
     * 统计供应商在售商品下的 SKU 数量
     *
     * @param accountId 供应商账号
     * @return 在售 SPU 下未删除的 SKU 行数
     */
    long countOnShelfSku(Long accountId);

    /**
     * sku分页查询
     */
    Page<SkuDTO> querySkuPage(SkuQuery skuQuery);

    /**
     * sku修改
     *
     * @param skuDTO 待更新 SKU
     * @return 命中行数, 0 表示 SKU 已不存在
     */
    int skuUpdate(SkuDTO skuDTO);

    /**
     * sku保存
     */
    default void skuSave(SkuDTO skuDTO) {
        skuListSave(List.of(skuDTO));
    }
    /**
     * sku批量保存
     */
    void skuListSave(List<SkuDTO> skuDTOList);
    /**
     * sku集合查询
     */
    default List<SkuDTO> skuVOList(SkuQuery skuQuery) {
        return querySkuPage(skuQuery.resetQueryList()).getRecords();
    }
    /**
     * sku批量删除
     */
    void skuDeleteByQuery(SkuQuery skuDelete);


    List<SpuCategoryVO> countSpuByCategory(List<Long> categoryIdList);

    <T> List<T> spuList(SpuQuery spuQuery, Class<T> clazz);

    Long spuId(SpuEnum.ChannelType channelType, String outSpuId, PlatformTypeEnum platformType);

    int editStateById(SpuEnum.State state, List<Long> spuIdList);

    /**
     * 首次进入在售状态时记录首次上架时间
     *
     * <p>仅写入一次: 已存在首次上架时间时不更新, 保证下架重上不重置</p>
     *
     * @param spuIdList SPU 主键集合
     * @return 命中行数
     */
    int markFirstListTime(List<Long> spuIdList);

    /**
     * 原子扣减 SKU 库存
     *
     * <p>执行 {@code UPDATE sku SET stock = stock - quantity WHERE id = skuId}，
     * 不校验库存是否充足（不做超卖拦截）。</p>
     *
     * @param skuId    SKU 主键
     * @param quantity 扣减数量（正整数）
     */
    void deductStock(Long skuId, int quantity);

    /**
     * 原子追加 SKU 库存
     *
     * @param skuId    SKU 主键
     * @param quantity 追加数量（正整数）
     */
    void addStock(Long skuId, int quantity);

    /**
     * 按主键查询单个 SKU
     *
     * @param skuId SKU 主键
     * @return SKU DTO，不存在返回 null
     */
    SkuDTO findSkuById(Long skuId);

    /** 查询指定平台的外部商品引用，仅返回本地运费模板 ID 和上游商品 ID。 */
    List<SpuDTO> listByFreightTemplateIds(Set<Long> templateIds, PlatformTypeEnum platformType);
}
