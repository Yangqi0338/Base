package com.newzkl.platform.base.biz.finance.application.provider;

import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.facade.GoodsSeatFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 商品位Facade实现 (供plugin-audit跨域调用)
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class GoodsSeatProvider implements GoodsSeatFacade {

    private final GoodsSeatService goodsSeatService;

    @Override
    public void supplierSubmitSubGoodsSeat(Long supplierId, String spuCode) {
        goodsSeatService.supplierSubmitSubGoodsSeat(supplierId, spuCode);
    }

    @Override
    public void goodsAuditFailAddGoodsSeat(Long supplierId, String spuCode) {
        goodsSeatService.goodsAuditFailAddGoodsSeat(supplierId, spuCode);
    }

    @Override
    public void channelSubGoodsSeat(Long channelId, Integer num, String joinRecordKey) {
        goodsSeatService.channelSubGoodsSeat(channelId, num, joinRecordKey);
    }
}
