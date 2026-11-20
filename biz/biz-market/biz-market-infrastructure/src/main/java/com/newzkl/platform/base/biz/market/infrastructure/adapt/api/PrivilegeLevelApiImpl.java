package com.newzkl.platform.base.biz.market.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.facade.PrivilegeLevelFacade;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelListRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.PrivilegeLevelRpcQuery;
import com.newzkl.platform.base.biz.market.domain.adapt.api.PrivilegeLevelApi;
import com.newzkl.platform.base.biz.market.model.dto.market.PrivilegeLevelDTO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.PrivilegeEnum;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code PrivilegeLevelApi} 实现
 *
 * @author KC
 */
@Component("marketPrivilegeLevelApi")
public class PrivilegeLevelApiImpl implements PrivilegeLevelApi {

    @RpcReference
    private PrivilegeLevelFacade privilegeLevelFacade;

    @Override
    public PrivilegeLevelDTO level(Long levelId) {
        PrivilegeLevelRpcQuery query = new PrivilegeLevelRpcQuery();
        query.setLevelId(levelId);
        return TransferUtils.transfer(privilegeLevelFacade.getLevel(query), PrivilegeLevelDTO.class);
    }

    @Override
    public List<PrivilegeLevelDTO> listLevels(AccountEnum.Client client, PrivilegeEnum.PlanType planType) {
        PrivilegeLevelListRpcQuery query = new PrivilegeLevelListRpcQuery();
        query.setClient(client);
        query.setPlanType(planType);
        return TransferUtils.transfers(privilegeLevelFacade.listLevels(query), PrivilegeLevelDTO.class);
    }
}
