package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.biz.store.model.store.entity.StoreStyle;

/**
 * 模板域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface TemplateApi {


    StoreStyle copyStyle(Object o);
}
