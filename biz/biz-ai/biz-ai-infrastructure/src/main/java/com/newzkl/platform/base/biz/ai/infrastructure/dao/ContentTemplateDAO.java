package com.newzkl.platform.base.biz.ai.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.ai.infrastructure.entity.ContentTemplateDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 内容模板数据库访问接口
 */
@Mapper
public interface ContentTemplateDAO extends BaseMapper<ContentTemplateDO> {
}
