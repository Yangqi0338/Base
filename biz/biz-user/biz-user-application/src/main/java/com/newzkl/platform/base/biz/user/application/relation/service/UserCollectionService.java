package com.newzkl.platform.base.biz.user.application.relation.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.user.model.relation.req.UncollectedProductReq;
import com.newzkl.platform.base.biz.user.model.relation.req.UserCollectionCreateReq;
import com.newzkl.platform.base.biz.user.model.relation.query.UserCollectionQuery;
import com.newzkl.platform.base.biz.user.model.relation.req.UserCollectionReq;
import com.newzkl.platform.base.biz.user.model.relation.dto.UserCollectionDTO;

import java.util.List;

/**
 * 用户收藏应用服务
 *
 * <p>迁移自旧 {@code com.zkl.scm.user.application.service.IUserCollectionService}。
 * 沿用旧分层 (application), 因含"查已删记录 → 复活 or 新建"多步编排。</p>
 *
 * <p>跨域富化已接线 (2026-09-15, planning 57): 经 biz-user 出站端口
 * {@code StoreGoodsApi}(domain adapt/api) → biz-market {@code StoreGoodsFacade}:</p>
 * <ul>
 *   <li>collect 前校验铺货有效性并回填 storeId/spuId/skuId/price (对等旧
 *       {@code IDistributionRpcFacade.selectById})。</li>
 *   <li>list/page 出参富化实时 price/sellNum/spuName/mainImage/storeId (对等旧
 *       {@code ISpuFacade.apiSpuVOList} + {@code IDistributionRpcFacade.listByIds/queryGoodsSellNum})。
 *       storeName 旧系统本就未富化, 不补。</li>
 * </ul>
 *
 * <p>删除口径: 取消收藏 = 物理删(对齐旧语义), 故 check 命中即真收藏, 再收藏必新建。</p>
 *
 * @author KC
 */
public interface UserCollectionService {

    /**
     * 收藏商品
     *
     * <p>同一用户对同一铺货已有记录（含已逻辑删除）时直接回该记录, 不重复新增。</p>
     *
     * @param req 收藏创建请求
     * @return 收藏记录
     */
    UserCollectionDTO collectProduct(UserCollectionCreateReq req);

    /**
     * 取消收藏商品
     *
     * @param req 取消收藏请求
     * @return 是否成功
     */
    boolean uncollectProduct(UncollectedProductReq req);

    /**
     * 取消当前账号的全部失效收藏
     *
     * @return 是否成功
     */
    Boolean uncollectedInvalidProduct();

    /**
     * 查询用户的全部收藏
     *
     * @param userId 用户ID
     * @return 收藏列表
     */
    List<UserCollectionDTO> getUserCollections(Long userId);

    /**
     * 检查用户是否已收藏指定商品
     *
     * @param req 查询请求
     * @return 是否已收藏
     */
    boolean checkIsCollected(UserCollectionReq req);

    /**
     * 分页查询用户收藏
     *
     * @param query 分页查询
     * @return 收藏分页
     */
    Page<UserCollectionDTO> getUserCollectionsPage(UserCollectionQuery query);
}
