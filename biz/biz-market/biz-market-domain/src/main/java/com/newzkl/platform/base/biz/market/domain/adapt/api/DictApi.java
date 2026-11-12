package com.newzkl.platform.base.biz.market.domain.adapt.api;

/**
 * 字典域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface DictApi {

    /**
     * 按字典键取值
     *
     * @param code 字典键
     * @return 字典值, 无则 null
     */
    String get(Long code);
}
