package com.newzkl.platform.base.biz.finance.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.finance.domain.adapt.api.SeatPackageApi;
import com.newzkl.platform.base.biz.finance.model.support.SeatPackageApiVO;
import com.newzkl.platform.base.biz.goods.facade.SeatPackageFacade;
import com.newzkl.platform.base.biz.goods.facade.model.SeatPackageFacadeVO;
import com.newzkl.platform.base.biz.goods.facade.model.SeatPackageRpcQuery;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@code SeatPackageApi} 的跨域实现
 *
 * <p>经 {@code SeatPackageFacade} 调 biz-goods 的席位套餐查询能力 (席位套餐属虚拟商品)。对等旧
 * {@code @DubboReference IStoreFacade#seatPackageVO}: Base 当前为单体, facade 实现
 * ({@code SeatPackageFacadeProvider}) 与本类同上下文, 直接按接口注入即可; 将来拆服务时改为
 * 远程 consumer, 本类与领域层零改动</p>
 *
 * @author KC
 */
@Slf4j
@Component
public class SeatPackageApiImpl implements SeatPackageApi {

    @RpcReference
    private SeatPackageFacade seatPackageFacade;

    /**
     * 按 id 查席位套餐
     *
     * <p>facade 契约 packagePrice 为 Long 分, 此处显式 Money.of(分) 转 Money;
     * 禁止按名拷贝直灌 (分会被当成元, 金额放大 100 倍)</p>
     *
     * @param seatPackageId 席位套餐 id
     * @return 席位套餐投影; 不存在时返回 null
     */
    @Override
    public SeatPackageApiVO seatPackageVO(Long seatPackageId) {
        SeatPackageFacadeVO facadeVO = seatPackageFacade.seatPackageVO(SeatPackageRpcQuery.of(seatPackageId));
        if (facadeVO == null) {
            return null;
        }
        return TransferUtils.transfer(facadeVO, SeatPackageApiVO::new,
                (c, v) -> v.setPackagePrice(c.getPackagePrice() == null ? null : Money.of(c.getPackagePrice())));
    }
}
