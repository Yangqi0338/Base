package com.newzkl.platform.base.biz.order.facade;

import com.newzkl.platform.base.biz.order.facade.model.freight.FreightTemplateRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.freight.FreightTemplateRpcVO;

import java.util.List;

/**
 * 运费模板对外契约
 *
 * @author KC
 */
public interface FreightTemplateFacade {

    /**
     * 按主键批量查询运费模板
     *
     * @param query 查询条件
     * @return 运费模板列表, 未查到的 id 不出现在结果中
     */
    List<FreightTemplateRpcVO> listByIds(FreightTemplateRpcQuery query);
}
