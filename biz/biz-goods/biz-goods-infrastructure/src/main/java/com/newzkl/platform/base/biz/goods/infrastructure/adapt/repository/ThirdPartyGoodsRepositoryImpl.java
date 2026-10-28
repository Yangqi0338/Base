package com.newzkl.platform.base.biz.goods.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.goods.domain.adapt.repository.ThirdPartyGoodsRepository;
import com.newzkl.platform.base.biz.goods.facade.model.thirdparty.ThirdPartyGoodsRecordDTO;
import com.newzkl.platform.base.biz.goods.infrastructure.dao.ThirdPartyGoodsRecordDAO;
import com.newzkl.platform.base.biz.goods.infrastructure.entity.ThirdPartyGoodsRecordDO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 第三方商品同步记录仓储实现
 *
 * @author KC
 */
@Repository
@RequiredArgsConstructor
public class ThirdPartyGoodsRepositoryImpl extends RepositorySupport implements ThirdPartyGoodsRepository {

    private final ThirdPartyGoodsRecordDAO recordDAO;

    @Override
    public ThirdPartyGoodsRecordDTO saveRecord(ThirdPartyGoodsRecordDTO request) {
        ThirdPartyGoodsRecordDO po = TransferUtils.transfer(request, ThirdPartyGoodsRecordDO.class);
        if (request.getId() == null) {
            recordDAO.insert(po);
            request.setId(po.getId());
        } else {
            recordDAO.updateById(po);
        }
        return request;
    }

}
