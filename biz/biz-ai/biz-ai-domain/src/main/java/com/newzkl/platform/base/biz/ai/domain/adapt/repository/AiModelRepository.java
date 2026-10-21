package com.newzkl.platform.base.biz.ai.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.model.AiModelDTO;
import com.newzkl.platform.base.biz.ai.model.model.AiModelPageQuery;
import com.newzkl.platform.base.biz.ai.model.model.AiModelSceneDTO;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * AI 模型及场景配置持久化端口
 *
 * <p>以模型为聚合根, 场景配置随模型整体读写</p>
 */
public interface AiModelRepository {

    /**
     * 分页查询模型及场景配置
     *
     * @param query 查询条件
     * @return 模型分页
     */
    Page<AiModelDTO> page(AiModelPageQuery query);

    /**
     * 按 ID 查询模型及场景配置
     *
     * @param id 模型 ID
     * @return 模型配置, 不存在时为空
     */
    Optional<AiModelDTO> findById(Long id);

    /**
     * 按模型编码查询模型及场景配置
     *
     * @param modelCode 模型编码
     * @return 模型配置, 不存在时为空
     */
    Optional<AiModelDTO> findByCode(String modelCode);

    /**
     * 查询已启用的场景配置
     *
     * @param modelId   模型 ID
     * @param sceneCode 场景编码
     * @return 场景配置, 模型非运行中或场景未启用时为空
     */
    Optional<AiModelSceneDTO> findEnabledScene(Long modelId, AiEnum.ModelSceneCode sceneCode);

    /**
     * 按能力类型查询运行中的模型
     *
     * @param type 模型能力类型
     * @return 模型分页
     */
    Page<AiModelDTO> findRunningByType(AiEnum.ModelType type);

    /**
     * 统计指定能力类型下运行中的模型数量
     *
     * @param type 模型能力类型
     * @return 运行中模型数, 无模型返回 0
     */
    int countRunningByType(AiEnum.ModelType type);

    /**
     * 按 ID 集合批量查询模型
     *
     * <p>只回模型主体字段, 不装载场景配置</p>
     *
     * @param ids 模型 ID 集合
     * @return 命中的模型列表, 空集合直接返回空列表
     */
    List<AiModelDTO> listByIds(Collection<Long> ids);

    /**
     * 保存模型及场景配置
     *
     * <p>场景按编码逐条合并, 未提交的场景保持不变</p>
     *
     * @param model 模型及场景配置
     * @return 模型 ID
     */
    Long save(AiModelDTO model);
}