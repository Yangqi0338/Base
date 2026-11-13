package com.newzkl.platform.base.biz.goods.domain.adapt.api;

import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.FreightTemplateInfo;

import java.util.Collection;
import java.util.Map;

/**
 * 运费模板域出站端口 (biz-goods → biz-order)
 *
 * <p>端口落 domain {@code adapt/api}, 实现落 infrastructure {@code adapt/api}
 * 以 {@code @RpcReference} 调对端 {@code FreightTemplateFacade}</p>
 */
public interface FreightTemplateApi {

    /**
     * 按主键批量映射运费模板信息
     *
     * @param templateIds 模板主键集合
     * @return 模板主键 → FreightTemplateInfo (查不到的不出现)
     */
    Map<Long, FreightTemplateInfo> mapByIds(Collection<Long> templateIds);
}
