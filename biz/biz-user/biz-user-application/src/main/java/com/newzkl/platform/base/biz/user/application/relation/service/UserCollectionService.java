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

    /**
     * 批量设置铺货收藏的有效状态(供 biz-store 选品上下架联动)
     *
     * @param storeGoodsIds 铺货记录ID集合
     * @param valid         目标有效状态, true=有效, false=无效
     */
    void validUserCollection(List<Long> storeGoodsIds, Boolean valid);
}
