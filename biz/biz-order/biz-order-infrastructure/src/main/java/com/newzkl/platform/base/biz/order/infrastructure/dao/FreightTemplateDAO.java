package com.newzkl.platform.base.biz.order.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.order.infrastructure.entity.FreightTemplateDO;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.stereotype.Repository;

/**
 * 运费模板 DAO
 *
 * @author KC
 */
@Mapper
@Repository
public interface FreightTemplateDAO extends BaseMapper<FreightTemplateDO> {
}