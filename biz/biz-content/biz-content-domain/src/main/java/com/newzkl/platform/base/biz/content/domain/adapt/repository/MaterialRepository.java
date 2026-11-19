package com.newzkl.platform.base.biz.content.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.content.model.entity.MaterialDTO;
import com.newzkl.platform.base.biz.content.model.query.MaterialQuery;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 素材持久化端口
 *
 * @author Reach
 */
public interface MaterialRepository {

    /**
     * 保存素材
     *
     * @param material 待保存素材
     * @return 素材主键
     */
    Long save(MaterialDTO material);

    /**
     * 分页查询素材
     *
     * @param query 查询条件
     * @return 素材分页
     */
    Page<MaterialDTO> page(MaterialQuery query);

    /**
     * 查询素材列表
     *
     * @param query 查询条件
     * @return 素材列表
     */
    List<MaterialDTO> list(MaterialQuery query);

    /**
     * 查询单个素材
     *
     * @param id 查询条件
     * @return 素材，未命中返回 null
     */
    MaterialDTO detail(Long id);

    /**
     * 查询单个素材
     *
     * @param query 查询条件
     * @return 素材，未命中返回 null
     */
    MaterialDTO detail(MaterialQuery query);

    /**
     * 统计素材数量
     *
     * @param query 查询条件
     * @return 素材数量
     */
    int count(MaterialQuery query);

    /**
     * 更新素材内容
     *
     * @param material 素材内容
     * @return 影响行数
     */
    int updateContent(MaterialDTO material);

    /**
     * 按预期状态更新素材审核状态
     *
     * @param materialId 素材主键
     * @param targetState 目标状态
     * @param expectedStates 允许的前置状态
     * @param auditTime 审核时间
     * @param reason 拒绝原因
     * @return 实际更新行数
     */
    int updateAuditState(Long materialId, AuditEnum.State targetState, List<AuditEnum.State> expectedStates,
                         LocalDateTime auditTime, String reason);

    /**
     * 按条件逻辑删除素材
     *
     * @param query 删除条件
     * @return 影响行数
     */
    int delete(MaterialQuery query);
}
