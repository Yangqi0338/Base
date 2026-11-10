package com.newzkl.platform.base.biz.store.domain.adapt.api;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.facade.ChannelConfigVO;
import com.newzkl.platform.base.common.ddd.model.vo.AccountInfo;

import java.util.List;
import java.util.Map;

/**
 * 渠道域跨服务出站端口 (outbound port)
 *
 * @author KC
 */
public interface ChannelApi {

    CommonEnum.YesOrNo getStorePermission(Long accountId);

    ChannelConfigVO getConfig();
}
