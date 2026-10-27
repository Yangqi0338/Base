package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.facade.PackOrderRpcVO;

/**
 * 打包订单域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface PackOrderApi {


    PackOrderRpcVO packOrderVO(Long orderNo);

    void paySuccess(Long orderNo);
}
