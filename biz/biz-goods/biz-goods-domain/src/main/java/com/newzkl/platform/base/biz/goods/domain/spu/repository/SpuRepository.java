package com.newzkl.platform.base.biz.goods.domain.spu.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuAttributeDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuAttributeQuery;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.rpc.model.order.OrderGoodsInfoVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.ddd.facade.GoodsVO;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;

import java.util.List;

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
     * sku分页查询
     */
    Page<SkuDTO> querySkuPage(SkuQuery skuQuery);

    /**
     * sku修改
     */
    void skuUpdate(SkuDTO skuDTO);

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

    /**
     * spuAttribute批量保存
     */
    void spuAttributeListSave(List<SpuAttributeDTO> spuAttributeDTOList);
    /**
     * spuAttribute批量删除
     */
    void attributeDeleteByQuery(SpuAttributeQuery spuAttributeQuery);
    /**
     * spuAttribute批量查询
     */
    List<SpuAttributeVO> querySpuAttributeList(SpuAttributeQuery spuAttributeQuery);

    List<SpuCategoryVO> countSpuByCategory(List<Long> categoryIdList);

    <T> List<T> spuList(SpuQuery spuQuery, Class<T> clazz);

    Long spuId(SpuEnum.ChannelType channelType, String outSpuId);

    int editStateById(SpuEnum.State state, List<Long> spuIdList);

}
