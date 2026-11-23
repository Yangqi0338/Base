package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.PromptTemplateDO;
import com.newzkl.platform.base.biz.ai.model.template.PromptTemplateQuery;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 提示词模板数据库访问接口
 */
@Mapper
public interface PromptTemplateDAO extends BaseMapper<PromptTemplateDO> {

    /**
     * 构建提示词模板查询条件
     *
     * @param query 查询参数
     * @return 查询条件, 恒非 null
     */
    default BaseLambdaQueryWrapper<PromptTemplateDO> getLw(PromptTemplateQuery query) {
        BaseLambdaQueryWrapper<PromptTemplateDO> wrapper = new BaseLambdaQueryWrapper<>(PromptTemplateDO.class);
        // 链式经过 MP 的 eq 后会退化为 LambdaQueryWrapper, 扩展方法须写在前面
        wrapper.notEmptyEq(PromptTemplateDO::getType, query.getType())
                .notEmptyEq(PromptTemplateDO::getCategory, query.getCategory())
                .notEmptyLike(PromptTemplateDO::getName, query.getName())
                .notEmptyEq(PromptTemplateDO::getStatus, query.getStatus());
        if (StrUtil.isNotBlank(query.getSceneCode())) {
            // 场景无关联模板时用 -1 占位, 保证返回空页而不是全量
            wrapper.in(PromptTemplateDO::getId,
                    CollUtil.isEmpty(query.getIdList()) ? List.of(-1L) : query.getIdList());
        }
        wrapper.orderBy(query);
        return wrapper;
    }
}
