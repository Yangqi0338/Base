package com.newzkl.platform.base.biz.finance.application.provider;

import com.newzkl.platform.base.biz.finance.application.purse.service.GoodsSeatService;
import com.newzkl.platform.base.biz.finance.facade.GoodsSeatFacade;
import com.newzkl.platform.base.biz.finance.facade.model.ChannelGoodsSeatRpcReq;
import com.newzkl.platform.base.biz.finance.facade.model.SupplierGoodsSeatRpcReq;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 商品位Facade实现 (供plugin-audit / biz-store 跨域调用)
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class GoodsSeatProvider implements GoodsSeatFacade {

    private final GoodsSeatService goodsSeatService;

    @Override
    public void supplierSubmitSubGoodsSeat(SupplierGoodsSeatRpcReq req) {
        Long supplierId = req.getSupplierId();
        String spuCode = req.getSpuCode();
        goodsSeatService.supplierSubmitSubGoodsSeat(supplierId, spuCode);
    }

    @Override
    public void goodsAuditFailAddGoodsSeat(SupplierGoodsSeatRpcReq req) {
        Long supplierId = req.getSupplierId();
        String spuCode = req.getSpuCode();
        goodsSeatService.goodsAuditFailAddGoodsSeat(supplierId, spuCode);
    }

    @Override
    public void channelSubGoodsSeat(ChannelGoodsSeatRpcReq req) {
        Long channelId = req.getChannelId();
        Integer num = req.getNum();
        String joinRecordKey = req.getJoinRecordKey();
        PurseEnum.User user = req.getUser();
        goodsSeatService.channelSubGoodsSeat(user, channelId, num, joinRecordKey);
    }

    @Override
    public void channelAddGoodsSeat(ChannelGoodsSeatRpcReq req) {
        Long channelId = req.getChannelId();
        Integer num = req.getNum();
        String joinRecordKey = req.getJoinRecordKey();
        PurseEnum.User user = req.getUser();
        goodsSeatService.channelAddGoodsSeat(user, channelId, num, joinRecordKey);
    }
}
