package com.newzkl.platform.base.biz.goods.facade;

import com.newzkl.platform.base.biz.goods.facade.model.SeatPackageFacadeVO;
import com.newzkl.platform.base.biz.goods.facade.model.SeatPackageRpcQuery;

/**
 * 席位套餐域对外契约 (inbound provider)
 *
 * <p>对等旧 {@code com.zkl.scm.terminal.interfaces.rpc.facede.IStoreFacade} 中被跨域调用的
 * 席位套餐查询能力。供 biz-finance 渠道商/供应商购买席位时按 id 取套餐数量与价格, 避免调用方直连
 * biz-goods 内部 domain / model</p>
 *
 * @author KC
 */
public interface SeatPackageFacade {

    /**
     * 按 id 查席位套餐对外投影
     *
     * @param query 席位套餐查询入参
     * @return 席位套餐投影; 不存在时返回 null
     */
    SeatPackageFacadeVO seatPackageVO(SeatPackageRpcQuery query);
}
