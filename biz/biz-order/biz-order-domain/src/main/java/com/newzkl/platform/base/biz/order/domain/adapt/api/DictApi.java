package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;

import java.util.List;

/**
 * 运营商域出站端口
 *
 * @author KC
 * @date
 */
public interface DictApi {

    OrderConfigVO get(Long id);

    void set(Long id, String value);
}
