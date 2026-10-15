package com.newzkl.platform.base.biz.order.infrastructure.adapt.api;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.facade.PurseFacade;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcQuery;
import com.newzkl.platform.base.biz.finance.facade.model.AccountTripartitePurseRpcVO;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.facade.HuiFuPurseInfo;
import com.newzkl.platform.base.biz.order.domain.adapt.api.PurseApi;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties;
import org.springframework.stereotype.Service;

@Service("orderPurseApi")
public class PurseApiImpl implements PurseApi {

    @RpcReference
    private PurseFacade purseFacade;

    @Override
    public HuiFuPurseInfo queryHuiFuPurse(Long accountId) {
        AccountTripartitePurseRpcVO tripartitePurseVO = purseFacade.queryAccountTripartitePurse(AccountTripartitePurseRpcQuery.of(accountId));
        String huifuId = tripartitePurseVO.getHuifuId();

        HuiFuPurseInfo huiFuPurseInfo = new HuiFuPurseInfo();
        huiFuPurseInfo.setAccountId(accountId);

        // 如果 汇付id为空, 且当前环境是开发环境, 则使用汇付测试id, 保证简易测试流程通畅
        if (StrUtil.isBlank(huifuId) && SecurityContextHolder.isDev()) {
            huifuId = FinanceProperties.HuiFuProperties.sysId;
        }
        huiFuPurseInfo.setHuifuId(huifuId);
        return huiFuPurseInfo;
    }
}
