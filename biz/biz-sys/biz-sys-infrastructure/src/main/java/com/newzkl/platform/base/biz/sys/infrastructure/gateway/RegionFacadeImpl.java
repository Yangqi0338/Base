package com.newzkl.platform.base.biz.sys.infrastructure.gateway;

import com.newzkl.platform.base.biz.sys.domain.service.RegionDomain;
import com.newzkl.platform.base.biz.sys.facade.RegionFacade;
import com.newzkl.platform.base.biz.sys.facade.model.RegionRpcQuery;
import com.newzkl.platform.base.biz.sys.model.region.vo.Area;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.RegionSimpleVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 行政区域跨域服务实现
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class RegionFacadeImpl implements RegionFacade {

    private final RegionDomain regionDomain;

    @Override
    public List<RegionSimpleVO> getRegionList(RegionRpcQuery query) {
        Integer parentCode = query.getParentCode();
        boolean flatten = query.isFlatten();
        List<Area> areaList = regionDomain.getRegionList(parentCode, flatten);
        return TransferUtils.transfers(areaList, RegionSimpleVO::new);
    }
}
