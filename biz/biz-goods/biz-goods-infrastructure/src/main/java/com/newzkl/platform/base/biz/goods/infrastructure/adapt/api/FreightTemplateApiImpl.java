package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.biz.goods.domain.adapt.api.FreightTemplateApi;
import com.newzkl.platform.base.biz.goods.model.goods.vo.spu.FreightTemplateInfo;
import com.newzkl.platform.base.biz.order.facade.FreightTemplateFacade;
import com.newzkl.platform.base.biz.order.facade.model.freight.FreightTemplateRpcQuery;
import com.newzkl.platform.base.biz.order.facade.model.freight.FreightTemplateRpcVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * {@code FreightTemplateApi} 跨域实现
 *
 * <p>经 {@link FreightTemplateFacade} 调 biz-order 运费模板能力</p>
 *
 * @author KC
 */
@Slf4j
@Component("goodsFreightTemplateApi")
public class FreightTemplateApiImpl implements FreightTemplateApi {

    @RpcReference
    private FreightTemplateFacade freightTemplateFacade;

    @Override
    public Map<Long, FreightTemplateInfo> mapByIds(Collection<Long> templateIds) {
        if (CollUtil.isEmpty(templateIds)) {
            return Collections.emptyMap();
        }
        List<Long> idList = templateIds.stream().filter(Objects::nonNull).distinct().toList();
        List<FreightTemplateRpcVO> list = freightTemplateFacade.listByIds(FreightTemplateRpcQuery.of(idList));
        if (CollUtil.isEmpty(list)) {
            log.debug("[goods][freight] 运费模板批量查询无结果 count={}", idList.size());
            return Collections.emptyMap();
        }
        return list.stream()
                .filter(vo -> vo.getId() != null)
                .collect(Collectors.toMap(
                        FreightTemplateRpcVO::getId,
                        vo -> TransferUtils.transfer(vo, FreightTemplateInfo.class),
                        (a, b) -> a));
    }
}
