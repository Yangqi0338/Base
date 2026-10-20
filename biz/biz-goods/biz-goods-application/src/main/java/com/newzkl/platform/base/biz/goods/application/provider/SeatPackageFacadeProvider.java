package com.newzkl.platform.base.biz.goods.application.provider;

import com.newzkl.platform.base.biz.goods.domain.virtual.service.SeatPackageDomain;
import com.newzkl.platform.base.biz.goods.facade.SeatPackageFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SeatPackageFacadeVO;
import com.newzkl.platform.base.biz.goods.facade.model.SeatPackageRpcQuery;
import com.newzkl.platform.base.biz.goods.model.goods.res.virtual.SeatPackageRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * {@code SeatPackageFacade} 的本域实现
 *
 * @author KC
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SeatPackageFacadeProvider implements SeatPackageFacade {

    private final SeatPackageDomain seatPackageDomain;

    /**
     * 按 id 查席位套餐对外投影
     *
     * @param query 席位套餐查询入参
     * @return 席位套餐投影; id 为空或套餐不存在时返回 null
     */
    @Override
    public SeatPackageFacadeVO seatPackageVO(SeatPackageRpcQuery query) {
        Long seatPackageId = query.getSeatPackageId();
        if (seatPackageId == null) {
            return null;
        }
        SeatPackageRes detail = seatPackageDomain.detail(seatPackageId);
        if (detail == null) {
            return null;
        }
        // facade 契约 packagePrice 保持 Integer 分 (防腐, 跨域消费方未迁 Money); 内部 Money → getCent 降回分
        return TransferUtils.transfer(detail, SeatPackageFacadeVO::new,
                (c, v) -> v.setPackagePrice(c.getPackagePrice() == null ? null : c.getPackagePrice().getCent()));
    }
}
