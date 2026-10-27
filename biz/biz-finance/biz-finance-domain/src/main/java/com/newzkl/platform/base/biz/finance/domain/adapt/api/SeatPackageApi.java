package com.newzkl.platform.base.biz.finance.domain.adapt.api;

import com.newzkl.platform.base.biz.finance.model.support.SeatPackageApiVO;

/**
 * 席位套餐跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface SeatPackageApi {

    /**
     * 按 id 查席位套餐
     *
     * @param seatPackageId 席位套餐 id
     * @return 席位套餐投影; 不存在时返回 null
     */
    SeatPackageApiVO seatPackageVO(Long seatPackageId);
}
