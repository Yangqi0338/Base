package com.newzkl.platform.base.biz.goods.facade;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.facade.model.CategoryIdRpcQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SkuQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuCursorRpcQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuIdRpcQuery;
import com.newzkl.platform.base.common.ddd.facade.*;

import java.util.List;

/**
 * @author muc_fang
 * @Description: 市场
 * @date 2023/11/214:13
 */
public interface ISpuFacade {
    /**
     * SKU列表
     * @param skuQuery
     * @return
     */
    List<ApiSkuVO> skuVOList(SkuQuery skuQuery);

    List<ApiSpuVO> spu(SpuQuery spuQuery);

    Page<ApiSpuVO> spuPage(SpuQuery spuQuery);

    /**
     * 按条件统计 SPU 数量
     *
     * <p>仅支持商品本表过滤条件，不支持市场关联条件，不按登录态追加查询条件</p>
     *
     * @param spuQuery SPU 查询条件，必须包含非空账号范围
     * @return SPU 数量
     */
    long countSpu(SpuQuery spuQuery);

    /**
     * 按 SPU 主键批量查询商品（系统级取数，供无登录态调用方使用）
     *
     * <p>出参与 {@link #spu(SpuQuery)} 同为 SPU 级契约, 但不含按当前登录身份装配的字段</p>
     *
     * @param query SPU 主键批量查询入参
     * @return 商品契约列表，无匹配返回空列表
     */
    List<ApiSpuVO> spuListByIds(SpuIdRpcQuery query);

    /**
     * 游标分页取审核通过的商品 ID（系统级取数，供无登录态调用方遍历商品池）
     *
     * <p>与铺货无关：返回的是平台商品池，不由任何渠道商的上架状态决定</p>
     *
     * @param query 游标分页查询入参 (lastSpuId 首页传 0; size 超过 200 按 200 处理)
     * @return 商品 ID 列表，无更多数据返回空列表
     */
    List<Long> pageSuccAuditSpuIds(SpuCursorRpcQuery query);

    /**
     * 查询分类及其全部下级分类主键
     *
     * <p>结果含传入分类自身, 供按分类树前缀过滤下游数据使用</p>
     *
     * @param query 分类子树查询入参
     * @return 分类主键列表, 无匹配返回空列表
     */
    List<Long> categoryIdListWithDescendants(CategoryIdRpcQuery query);
}
