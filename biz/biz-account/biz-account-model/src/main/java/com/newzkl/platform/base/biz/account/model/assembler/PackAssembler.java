package com.newzkl.platform.base.biz.account.model.assembler;

import com.newzkl.platform.base.biz.account.model.dto.PackOrderDTO;
import com.newzkl.platform.base.biz.account.model.pack.req.PackGoodsCommand;
import com.newzkl.platform.base.biz.account.model.pack.res.PackGoodsRes;
import com.newzkl.platform.base.biz.account.model.pack.res.PackOrderPreRes;
import com.newzkl.platform.base.biz.account.model.pack.res.PackOrderRes;
import com.newzkl.platform.base.biz.account.model.req.cmd.PackUpCheckCommand;
import com.newzkl.platform.base.common.ddd.facade.PackGoodsInfo;
import com.newzkl.platform.base.common.ddd.model.BaseConvert;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;

/**
 * 入会礼包转换器
 *
 * <p>统一 pack 域内 Res/Command/DTO 之间的转换, 替代散落在
 * PackOrderServiceImpl / PackGoodsFacadeImpl / PackOrderFacadeImpl 中的 TransferUtils 调用。</p>
 *
 * @author KC
 */
@Mapper(componentModel = "spring", uses = {BaseConvert.class})
public interface PackAssembler {

    /* ==================== G9: PackOrderServiceImpl ==================== */

    /**
     * 礼包商品出参 → 升级校验命令
     *
     * <p>amount / level / type 同名自动映射; packGoodsId 由调用方手动 set</p>
     */
    PackUpCheckCommand res2CheckCommand(PackGoodsRes res);

    /**
     * 礼包订单出参 → 预单出参
     *
     * <p>id / packLevel / packType / levelName / accountId 同名映射;
     * amount (Money) 由 {@code @AfterMapping} 从 Integer 分转换入</p>
     */
    PackOrderPreRes orderRes2PreRes(PackOrderRes res);

    /**
     * 礼包订单领域实体 → 预单出参
     *
     * <p>id / packLevel / packType / levelName / accountId 同名映射;
     * amount (Integer→Money) 由 {@code @AfterMapping} 分转换入</p>
     */
    PackOrderPreRes packOrder2PreRes(PackOrderDTO packOrder);

    /* ==================== G9: PackGoodsFacadeImpl ==================== */

    /**
     * 礼包商品出参 → 升级信息
     */
    PackGoodsInfo res2Info(PackGoodsRes res);

    /* ==================== G9: PackOrderFacadeImpl ==================== */
}
