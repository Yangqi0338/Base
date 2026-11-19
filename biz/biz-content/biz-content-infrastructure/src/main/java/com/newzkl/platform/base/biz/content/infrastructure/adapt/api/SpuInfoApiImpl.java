package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.domain.adapt.api.SpuInfoApi;
import com.newzkl.platform.base.biz.content.model.entity.SpuSimpleDTO;
import com.newzkl.platform.base.biz.goods.facade.ISpuFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SpuIdRpcQuery;
import com.newzkl.platform.base.biz.goods.facade.model.SpuRpcQuery;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.facade.ApiSpuVO;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 商品域 SPU 查询端口实现
 *
 * <p>跨域只在此触碰 goods 域 {@code ISpuFacade}; 系统级按主键取数, 不做登录态过滤</p>
 *
 * @author KC
 */
@Component
public class SpuInfoApiImpl implements SpuInfoApi {

    @RpcReference
    private ISpuFacade spuFacade;

    @Override
    public List<SpuSimpleDTO> listByIds(Long accountId, List<Long> spuIdList) {
        if (spuIdList == null || spuIdList.isEmpty()) {
            return List.of();
        }
        SpuRpcQuery query = new SpuRpcQuery();
        query.setIdList(spuIdList);
        query.setAccountId(accountId);
        query.resetQueryList();
        List<ApiSpuVO> spuList = spuFacade.spuPage(query).getRecords();
        return TransferUtils.transfers(spuList, SpuSimpleDTO::new);
    }
}
