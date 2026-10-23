package com.newzkl.platform.base.biz.user.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.user.model.relation.query.UserCollectionQuery;
import com.newzkl.platform.base.biz.user.model.relation.dto.UserCollectionDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;

import java.util.List;
import java.util.Optional;

/**
 * 用户收藏仓储接口
 *
 * @author sijiwang
 */
public interface UserCollectionRepository {

    /**
     * 保存或更新用户收藏
     *
     * @param userCollection 领域实体
     * @return 保存后的领域实体
     */
    UserCollectionDTO save(UserCollectionDTO userCollection);

    /**
     * 修改铺货的有效状态
     *
     * @param distributionId 铺货id
     * @param isValid        有效状态
     * @return 是否成功
     */
    Boolean validByDistributionId(Long distributionId, Integer isValid);

    /**
     * 根据用户ID查询其所有有效且未删除的收藏
     *
     * @param userId 用户ID
     * @return 收藏实体列表
     */
    List<UserCollectionDTO> findByUserId(Long userId);

    /**
     * 根据用户ID和商品ID查询收藏记录，包含已逻辑删除的记录
     *
     * @param userId              用户ID
     * @param storeGoodsId 铺货ID
     * @return 收藏实体
     */
    Optional<UserCollectionDTO> findWithDeletedByUserIdAndProductId(Long userId, Long storeGoodsId);

    /**
     * 物理删除收藏（取消收藏）
     *
     * @param id 收藏ID
     * @return 是否删除成功
     */
    boolean logicDeleteByUserIdAndProductId(Long id);

    /**
     * 根据用户ID分页查询其所有有效且未删除的收藏
     *
     * @param query 分页查询对象
     * @return 收藏实体分页
     */
    Page<UserCollectionDTO> findPageByUserId(UserCollectionQuery query);

    /**
     * 根据用户ID取消所有无效收藏
     *
     * @param accountId 账号ID
     * @return 是否成功
     */
    Boolean uncollectedInvalidProduct(Long accountId);

    /**
     * 按铺货ID批量修改收藏的有效状态(选品上下架联动)
     *
     * <p>条件更新 {@code store_goods_id IN (...)} 一次落库, 不区分收藏归属用户;
     * 逻辑删除行由 {@code @TableLogic} 自动排除。铺货ID集合为空时不做任何更新。</p>
     *
     * @param storeGoodsIds 铺货记录ID集合(铺货表主键)
     * @param isValid       目标有效状态(YES=有效, NO=失效)
     * @return 至少更新一行返回 true
     */
    Boolean validByDistributionIds(List<Long> storeGoodsIds, CommonEnum.YesOrNo isValid);
}
