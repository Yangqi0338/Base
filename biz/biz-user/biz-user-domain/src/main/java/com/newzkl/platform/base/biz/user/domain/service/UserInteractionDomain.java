package com.newzkl.platform.base.biz.user.domain.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.user.model.interaction.query.BatchInteractionQuery;
import com.newzkl.platform.base.biz.user.model.interaction.query.InteractionQuery;
import com.newzkl.platform.base.biz.user.model.interaction.res.BatchInteractionResult;
import com.newzkl.platform.base.biz.user.model.interaction.vo.InteractionRPCRes;
import com.newzkl.platform.base.biz.user.model.relation.req.InteractionAddReq;
import com.newzkl.platform.base.biz.user.model.relation.res.InteractionCountRes;
import com.newzkl.platform.base.common.ddd.model.enums.interaction.InteractionEnum;

import java.util.List;

/**
 * 用户互动领域服务（点赞/转发/浏览）
 *
 * @author KC
 */
public interface UserInteractionDomain {

    /**
     * 新增互动操作（点赞/转发/浏览）
     *
     * <p>同一用户对同一对象的同一操作重复提交时幂等回 true。</p>
     *
     * @param addVO 互动入参
     * @return 是否成功
     */
    boolean add(InteractionAddReq addVO);

    /**
     * 取消互动操作（物理删除记录）
     *
     * @param addVO 互动入参
     * @return 是否成功
     */
    boolean cancel(InteractionAddReq addVO);

    /**
     * 分页查询用户互动记录
     *
     * @param query 分页查询参数
     * @return 互动记录分页
     */
    Page<InteractionRPCRes> getUserInteractionsPage(InteractionQuery query);

    /**
     * 检查用户是否已对目标执行互动
     *
     * @param query 查询参数
     * @return 是否已互动
     */
    boolean checkIsInteracted(InteractionQuery query);

    /**
     * 统计目标对象的互动操作数量
     *
     * @param targetType 目标类型编码
     * @param targetId   目标ID
     * @param actionType 操作类型编码
     * @return 统计结果
     */
    InteractionCountRes countTargetInteractions(InteractionEnum.TargetTypeEnum targetType, Long targetId, InteractionEnum.ActionTypeEnum actionType);

    /**
     * 按目标类型与目标ID批量统计互动数
     *
     * @param targetTypeList 目标类型列表
     * @param targetIdList   目标ID列表
     * @return 按目标与操作类型分组的统计结果, 入参为空返回空列表
     */
    List<InteractionCountRes> batchCountTargetInteractions(List<InteractionEnum.TargetTypeEnum> targetTypeList,
                                                           List<Long> targetIdList);

    /**
     * 按目标批量统计互动操作数量 (分组计数, 无记录的目标不在结果中)
     *
     * @param targetType 目标类型编码
     * @param targetIds  目标ID集合
     * @param actionType 操作类型编码
     * @return 统计结果列表
     */
    List<InteractionCountRes> batchCountTargetInteractions(InteractionEnum.TargetTypeEnum targetType, List<Long> targetIds, InteractionEnum.ActionTypeEnum actionType);

    /**
     * 批量检查用户是否已对目标执行互动
     *
     * @param batchQuery 批量查询参数
     * @return 批量检查结果
     */
    List<BatchInteractionResult> batchCheckIsInteracted(BatchInteractionQuery batchQuery);
}
