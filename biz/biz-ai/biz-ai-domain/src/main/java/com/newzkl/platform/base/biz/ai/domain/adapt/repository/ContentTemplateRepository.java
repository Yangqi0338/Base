package com.newzkl.platform.base.biz.ai.domain.adapt.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplateDTO;
import com.newzkl.platform.base.biz.ai.model.template.ContentTemplatePageQuery;

import java.util.Optional;

/**
 * 内容模板持久化端口
 */
public interface ContentTemplateRepository {

    /**
     * 保存内容模板
     *
     * @param template 待保存的模板
     * @return 模板主键
     */
    Long save(ContentTemplateDTO template);

    /**
     * 分页查询内容模板
     *
     * @param query 查询条件
     * @return 模板分页
     */
    Page<ContentTemplateDTO> page(ContentTemplatePageQuery query);

    /**
     * 查启用的单条模板
     *
     * <p>同类型同场景有多条时取排序最靠前的一条</p>
     *
     * @param type     模板类型
     * @param category 使用场景代码
     * @return 启用模板, 无则空
     */
    Optional<ContentTemplateDTO> findEnabled(String type, String category);
}
