package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.SpuOwnershipApi;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * 商品归属校验端口实现
 *
 * <p>跨域只在此触碰 goods 域 {@code ISpuFacade}; 只读, 不改变商品状态</p>
 */
@Component
public class SpuOwnershipApiImpl implements SpuOwnershipApi {

    @RpcReference
    private ISpuFacade spuFacade;

    @Override
    public void requireOwned(Long accountId, Long spuId) {
        ApiSpuVO spu = spuFacade.spu(spuId);
        if (spu == null || !Objects.equals(accountId, spu.getAccountId())) {
            ThrowsException.exceptionMsg(BaseErrorCode.PARAM, "商品不存在或不属于当前账号");
        }
    }
}
