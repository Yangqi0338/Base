package com.newzkl.platform.base.biz.goods.domain.spu.service;

import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuReq;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.goods.model.goods.dto.spu.SpuDTO;
import com.newzkl.platform.base.biz.goods.model.goods.dto.thirdparty.ThirdPartyGoodsSnapshotDTO;
import com.newzkl.platform.base.biz.goods.model.goods.query.spu.SpuCategoryQuery;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuCategoryReq;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SpuPurchasePriceUpdateCommand;
import com.newzkl.platform.base.biz.goods.model.goods.req.spu.SkuStockDeductCommand;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuAuditRes;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuStateCountRes;
import com.newzkl.platform.base.biz.goods.model.goods.res.spu.SpuUpdateRes;
import com.newzkl.platform.base.biz.goods.model.goods.vo.brand.SpuCategoryVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SkuVO;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.SpuVO;
import com.newzkl.platform.base.biz.goods.rpc.model.spu.SkuQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.facade.SkuOrderMessageVO;
import com.newzkl.platform.base.common.ddd.model.vo.MaterialInfo;
import com.newzkl.platform.base.biz.goods.model.goods.query.SpuQuery;

import java.util.List;
import java.util.Map;

/**
 * spu领域
* @author fang
*/
public interface SpuDomain {
    /**
     * spu草稿创建
     */
    Long spuPreSave(SpuDTO spuDTO);

    /**
     * spu创建
     */
    Long spuCreate(SpuReq req);

    /**
     * spu删除并新增
     */
    void spuPreUpdate(SpuDTO spuDTO);

    /**
     * spu实体
     */
    SpuDTO detail(Long id);

    /**
     * spu修改
     */
    SpuUpdateRes spuUpdate(SpuDTO spuDTO);

    /**
     * spu修改（使用 SpuReq）
     *
     * @param req 商品请求
     */
    void spuUpdate(SpuReq req);

    /**
     * 追加绑定 SPU 的素材视频
     *
     * @param accountId 当前供应商账号
     * @param spuId SPU 主键
     * @param video 素材引用列表，空列表不修改绑定
     */
    void appendSpuVideos(Long accountId, Long spuId, List<MaterialInfo> video);

    /**
     * 同步第三方商品快照
     *
     * <p>只覆盖第三方商品字段, 保留平台分类/品牌/采购价/建议销售价等平台专属字段;
     * SKU 按外部 SKU ID 对齐, 缺失或渠道不可售的 SKU 置不可售且不删除本地行</p>
     *
     * @param snapshot 第三方商品快照
     */
    void syncThirdPartyGoods(ThirdPartyGoodsSnapshotDTO snapshot);
    /**
     * 商品审批通过
     * @param spuVO 供应商提交的商品
     * @param skuSalePriceJson 平台修改的数据
     */
    void spuAuditSuccess(SpuVO spuVO, Map<Long, String> skuSalePriceMap);
    /**
     * 上下架
     * @param enable
     * @param spuIdList
     */
    int spuUp(CommonEnum.YesOrNo enable, List<Long> spuIdList);
    /**
     * Sku列表
     * @param skuQuery
     * @return
     */
    List<SkuVO> skuVOList(SkuQuery skuQuery);
    /**
     * 商品上传审核失败
     * @param spuVO
     * @param lastRefuseReason
     */
    void spuAuditFail(SpuVO spuVO, String lastRefuseReason);
    /**
     * 商品上传提交审核
     *
     * <p>CAS 流转: 仅 未提交/已拒绝/已终止 态可提交, 否则抛 {@code SpuErrorCode.AUDIT_STATE},
     * 防连点/并发重复提交 (重复提交会连带商品位重复扣减)</p>
     *
     * @param spuId SPU 主键
     */
    void spuSubmit(Long spuId);
    /**
     * 商品上传终止
     * @param spuVO
     */
    void spuAuditStop(SpuVO spuVO);

    /**
     * 删除SPU (连同 SKU 与属性)
     *
     * <p>仅审核态为待提交 (CUSTOM) 可删, 已提交 (占商品位/入审核流) 抛
     * {@code SpuErrorCode.AUDIT_STATE}, 须先经终止/拒绝流程回退</p>
     *
     * @param spuIdList SPU 主键列表
     */
    void spuDelete(List<Long> spuIdList);

    /**
     * 按支付成功订单商品行累加 SPU 销量
     *
     * <p>按 spuId 聚合有效商品数量, 只增不减; 退款不处理</p>
     *
     * @param skuOrderList 订单商品行
     */
    void increaseSellNum(List<SkuOrderMessageVO> skuOrderList);

    /**
     * 平台修改采购价
     *
     * <p>仅供应商商品、仅 {@code PLATFORM_DOWN}/{@code DOWN} 状态可改；单 SPU、部分 SKU 提交，
     * 同事务刷新铺货采购价快照。</p>
     *
     * @param command 采购价修改命令
     */
    void updatePurchasePrice(SpuPurchasePriceUpdateCommand command);

    /**
     * spu分页查询
     */
    Page<SpuVO> querySpuPage(SpuQuery spuQuery);

    /**
     * 按条件统计 SPU 数量
     *
     * @param spuQuery SPU 查询条件，必须包含非空账号范围
     * @return SPU 数量
     */
    long countSpu(SpuQuery spuQuery);

    /**
     * 统计账号全部 SPU 的销售状态数量
     *
     * @param accountId 供应商账号
     * @return 全部状态计数，未命中状态数量为 0
     */
    List<SpuStateCountRes> spuStateCounts(Long accountId);

    /**
     * spu审核分页查询
     *
     * <p>复用 {@link #querySpuPage} 的查询链, 出参收窄为审核决策必需字段</p>
     *
     * @param spuQuery spu查询条件
     * @return 审核出参分页
     */
    Page<SpuAuditRes> spuAuditPage(SpuQuery spuQuery);

    /**
     * spu批量删除
     */
    SpuVO voByQuery(SpuQuery spuQuery);

    /**
     * spu批量查询
     */
    List<SpuVO> listSelect(SpuQuery spuQuery);

    /**
     * 游标分页查询审核通过的商品 ID（供无登录态的系统调用方遍历商品池）
     *
     * @param lastSpuId 上一页最后一个商品 ID，首页传 0
     * @param size      单页条数，超过 200 按 200 处理
     * @return 商品 ID 列表，无更多数据返回空列表
     */
    List<Long> pageSuccAuditSpuIds(Long lastSpuId, Integer size);

    /**
     * 分类保存
     *
     * @return
     */
    Long categorySave(SpuCategoryReq categoryReq);

    /**
     * 分类删除
     *
     * @return
     */
    void categoryDelete(List<Long> idList);

    /**
     * 分类列表
     *
     * @param categoryQuery
     * @return
     */
    List<SpuCategoryVO> categoryList(SpuCategoryQuery categoryQuery);

    /**
     * 分类详情
     *
     * @param id
     * @return
     */
    SpuCategoryVO category(Long id);

    /**
     * 分类树
     *
     * @param categoryQuery
     * @return
     */
    List<SpuCategoryVO> categoryTree(SpuCategoryQuery categoryQuery);

    /**
     * 查询分类及其全部下级分类主键
     *
     * <p>结果含传入分类自身</p>
     *
     * @param categoryId 分类主键, 为空返回空列表
     * @return 分类主键列表
     */
    List<Long> categoryIdListWithDescendants(Long categoryId);

    /**
     * 查询 SPU 关联的短视频列表
     *
     * <p>经素材关联表取素材域短视频, 缺失素材自动跳过</p>
     *
     * @param spuId SPU 主键
     * @return 短视频列表, 未绑定返回空列表
     */
    List<SpuVO.VideoVO> videoList(Long spuId);

    /**
     * 批量扣减 SKU 库存并发布变更事件
     *
     * <p>不校验库存充足性（不做超卖拦截），每行独立原子扣减后发 MQ 事件。
     * 扣减失败（SKU 不存在等）仅记录日志，不回滚其他行。</p>
     *
     * @param items   扣减明细
     * @param orderNo 来源订单号（用于事件溯源）
     */
    void deductStock(List<SkuStockDeductCommand> items, String orderNo);

    /**
     * 供应商追加 SKU 库存
     *
     * <p>校验：调用方须为 SUPPLIER 身份、SKU 归属调用方账号、SKU 所属 SPU 非三方货盘商品。
     * 追加后发布 {@code stock:change} 事件（delta 为正）。</p>
     *
     * @param skuId      SKU 主键
     * @param quantity   追加数量（正整数）
     * @param operatorId 操作账号 ID（用于事件溯源）
     */
    void addStock(Long skuId, int quantity, Long operatorId);
}
