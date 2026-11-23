package com.newzkl.platform.base.biz.ai.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.model.enums.AiEnum;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateQuery;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 提示词模板持久化端口
 *
 * <p>每个方法只命中一次持久化动作; 模板与场景关联的组装、事务边界由领域服务编排</p>
 */
public interface PromptTemplateRepository {

    /**
     * 新增模板
     *
     * @param template 待新增的模板
     * @return 模板主键
     */
    Long insert(PromptTemplateDTO template);

    /**
     * 按主键查询模板
     *
     * @param id 模板主键
     * @return 模板, 不存在返回 null
     */
    PromptTemplateDTO findById(Long id);

    /**
     * 按主键更新模板
     *
     * @param template 待更新的模板
     */
    void update(PromptTemplateDTO template);

    /**
     * 修改模板状态
     *
     * @param id     模板主键
     * @param status 状态
     */
    void updateStatus(Long id, CommonEnum.YesOrNo status);

    /**
     * 按主键删除模板
     *
     * @param id 模板主键
     */
    void deleteById(Long id);

    /**
     * 分页查询模板
     *
     * @param query 查询条件
     * @return 模板分页
     */
    Page<PromptTemplateDTO> page(PromptTemplateQuery query);

    /**
     * 按使用场景查命中的模板主键
     *
     * @param sceneCode 使用场景编码
     * @return 模板主键集合, 无命中返回空集合
     */
    List<Long> findTemplateIdsBySceneCode(String sceneCode);

    /**
     * 查指定类型、主键集合内启用的模板
     *
     * <p>按排序值与主键升序返回</p>
     *
     * @param type     模板类型
     * @param ids      模板主键集合
     * @param category 提示词分类, 为空时不筛选
     * @return 启用模板, 无命中返回空集合
     */
    List<PromptTemplateDTO> findByTypeAndIds(String type, Collection<Long> ids, AiEnum.PromptCategory category);

    /**
     * 批量查模板的场景编码
     *
     * @param templateIds 模板主键集合
     * @return 模板主键 → 场景编码列表, 无关联的模板不在结果中
     */
    Map<Long, List<String>> findSceneCodesByTemplateIds(Collection<Long> templateIds);

    /**
     * 删除模板的全部场景关联
     *
     * @param templateId 模板主键
     */
    void deleteScenesByTemplateId(Long templateId);

    /**
     * 新增模板与场景的关联
     *
     * @param templateId 模板主键
     * @param sceneCode  使用场景编码
     */
    void insertScene(Long templateId, String sceneCode);
}
