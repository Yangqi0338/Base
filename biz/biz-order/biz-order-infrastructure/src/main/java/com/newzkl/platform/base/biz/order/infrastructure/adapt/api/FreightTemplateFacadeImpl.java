package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.order.domain.freight.repository.FreightTemplateRepository;
import com.newzkl.platform.base.biz.order.facade.FreightTemplateFacade;
import com.newzkl.platform.base.biz.order.facade.model.freight.FreightTemplateRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.freight.FreightTemplateRpcVO;
import com.newzkl.platform.base.biz.order.model.pallet.FreightTemplateDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 运费模板 Facade 实现
 *
 * @author KC
 */
@Service
@RequiredArgsConstructor
public class FreightTemplateFacadeImpl implements FreightTemplateFacade {

    private final FreightTemplateRepository freightTemplateRepository;

    @Override
    public List<FreightTemplateRpcVO> listByIds(FreightTemplateRpcQuery query) {
        if (query == null || CollUtil.isEmpty(query.getIds())) {
            return Collections.emptyList();
        }
        return query.getIds().stream()
                .map(id -> freightTemplateRepository.findById(id))
                .filter(Objects::nonNull)
                .map(dto -> TransferUtils.transfer(dto, FreightTemplateRpcVO.class))
                .toList();
    }
}
