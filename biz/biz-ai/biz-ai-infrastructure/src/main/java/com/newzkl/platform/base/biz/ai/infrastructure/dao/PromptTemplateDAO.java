package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateDO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplatePageQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

/**
 * 提示词模板数据库访问接口
 */
@Mapper
public interface PromptTemplateDAO extends BaseMapper<PromptTemplateDO> {

    /**
     * 构建提示词模板查询条件
     *
     * <p>场景过滤命中的模板 ID 由 {@link PromptTemplatePageQuery#getTemplateIds()} 承载,
     * null 表示不按场景过滤。</p>
     *
     * @param query 查询参数
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<PromptTemplateDO> getLw(PromptTemplatePageQuery query) {
        BaseLambdaQueryWrapper<PromptTemplateDO> wrapper = new BaseLambdaQueryWrapper<>(PromptTemplateDO.class);
        // 链式经过 MP 的 eq 后会退化为 LambdaQueryWrapper, 扩展方法须写在前面
        wrapper.notEmptyEq(PromptTemplateDO::getType, query.getType())
                .notEmptyLike(PromptTemplateDO::getName, query.getName())
                .eq(query.getStatus() != null, PromptTemplateDO::getStatus, query.getStatus());
        Collection<Long> ids = query.getTemplateIds();
        if (ids != null) {
            wrapper.in(PromptTemplateDO::getId, ids.isEmpty() ? List.of(-1L) : ids);
        }
        wrapper.orderByAsc(PromptTemplateDO::getSort, PromptTemplateDO::getId);
        wrapper.orderBy(query);
        return wrapper;
    }
}
