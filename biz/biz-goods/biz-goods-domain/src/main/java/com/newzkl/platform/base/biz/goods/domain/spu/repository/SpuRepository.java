package com.newzkl.platform.base.biz.goods.domain.spu.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SkuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuAttributeDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuAttributeQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.IndexCountRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuAttributeVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.common.ddd.facade.GoodsCountVO;
import com.newzkl.platform.base.common.ddd.facade.GoodsVO;
import com.newzkl.platform.base.biz.goods.rpc.model.order.OrderGoodsInfoVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.ddd.facade.SpuQuery;
import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import com.newzkl.platform.base.common.ddd.model.query.TimeQuery;

import java.util.List;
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
     * spu删除
     */
    void spuDelete(Long id);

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
    void spuUpdate(SpuDTO spu);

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
     * sku删除
     */
    void skuDeleteBySpuId(Long spuId);

    /**
     * spuAttribute批量保存
     */
    void spuAttributeListSave(List<SpuAttributeDTO> spuAttributeDTOList);
    /**
     * spuAttribute批量删除
     */
    void attributeDeleteByQuery(SpuAttributeQuery spuAttributeQuery);
    /**
     * spuAttribute查询
     */
    SpuAttributeVO spuAttributeById(Long spuAttributeId);
    /**
     * spuAttribute分页查询
     */
    Page<SpuAttributeVO> querySpuAttributePage(SpuAttributeQuery spuAttributeQuery);
    /**
     * spuAttribute批量查询
     */
    List<SpuAttributeVO> querySpuAttributeList(SpuAttributeQuery spuAttributeQuery);
    /**
     * spuAttribute删除
     */
    void spuAttributeDeleteBySpuId(Long spuId);

    List<SpuCategoryVO> countSpuByCategory(List<Long> categoryIdList);

    <T> List<T> spuList(SpuQuery spuQuery, Class<T> clazz);

    /**
     * 查询订单商品信息
     * storeId 门店id 0：api接口查选品  >0：门店id，查铺货
     * @return
     */
    List<OrderGoodsInfoVO> queryOrderGoodsInfoVOList(List<GoodsVO> goods, Long channelId, Long storeId);

    Long spuId(SpuEnum.ChannelType channelType, String outSpuId);

    int editStateById(SpuEnum.State state, List<Long> spuIdList);

    OrderGoodsInfoVO queryOrderSkuInfoVOList(Long skuId);

    /**
     * 商品统计
     *
     * @param supplierId
     * @return
     */
    GoodsCountVO goodsCountVO(Long supplierId);

}
