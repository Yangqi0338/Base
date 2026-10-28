package com.newzkl.platform.base.biz.goods.domain.adapt.repository;

import com.newzkl.platform.base.biz.goods.facade.model.thirdparty.ThirdPartyGoodsRecordDTO;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import java.util.List;

/**
 * 第三方商品同步记录仓储
 *
 * @author KC
 */
public interface ThirdPartyGoodsRepository {

    ThirdPartyGoodsRecordDTO saveRecord(ThirdPartyGoodsRecordDTO request);
    List<ThirdPartyGoodsRecordDTO> findByStatus(ThirdPartyOrderEnum.PlatformTypeEnum platformType, CommonEnum.RequestStatusEnum status, String interfaceName);
}
