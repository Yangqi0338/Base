package com.newzkl.platform.base.biz.account.application.pack.rpc;

import com.newzkl.platform.base.biz.account.domain.service.PackGoodsDomain;
import com.newzkl.platform.base.biz.account.facade.PackGoodsFacade;
import com.newzkl.platform.base.biz.account.facade.model.PackGoodsRpcQuery;
import com.newzkl.platform.base.biz.account.facade.model.PackGoodsRpcRes;
import com.newzkl.platform.base.biz.account.facade.model.PackGoodsSaveDTO;
import com.newzkl.platform.base.biz.account.model.assembler.PackAssembler;
import com.newzkl.platform.base.biz.account.model.pack.req.PackGoodsCommand;
import com.newzkl.platform.base.biz.account.model.pack.res.PackGoodsRes;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 入会礼包商品对外契约实现 (inbound provider)
 *
 * <p>{@link PackGoodsFacade} 的 provider 侧实现, 落编排层。将 facade 自带 model
 * 与域内 model 互转 (facade 物理禁引 biz-user-model, 转换只发生在本 impl)。
 * 消费方 = biz-account {@code PackGoodsApi}。</p>
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class PackGoodsProvider implements PackGoodsFacade {

    private final PackGoodsDomain packGoodsDomain;

    @Override
    public Long save(PackGoodsSaveDTO dto) {
        PackGoodsCommand command = TransferUtils.transfer(dto, PackGoodsCommand::new);
        return packGoodsDomain.packGoodsSave(command);
    }

    @Override
    public PackGoodsRpcRes findByTypeAndLevel(PackGoodsRpcQuery query) {
        AccountEnum.Identity type = query.getType();
        Integer level = query.getLevel();
        PackGoodsRes res = packGoodsDomain.findByTypeAndLevel(type, level);
        if (res == null) {
            return null;
        }
        return TransferUtils.transfer(res, PackGoodsRpcRes::new);
    }
}
