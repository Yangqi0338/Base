package com.newzkl.platform.base.biz.goods.domain.adapt.repository;

import com.newzkl.platform.base.biz.goods.facade.model.thirdparty.ThirdPartyGoodsRecordDTO;

/**
 * 第三方商品同步记录仓储
 *
 * @author KC
 */
public interface ThirdPartyGoodsRepository {

    ThirdPartyGoodsRecordDTO saveRecord(ThirdPartyGoodsRecordDTO request);
}
