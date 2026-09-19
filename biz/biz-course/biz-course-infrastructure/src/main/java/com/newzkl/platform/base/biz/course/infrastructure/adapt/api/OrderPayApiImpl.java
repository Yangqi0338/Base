package com.newzkl.platform.base.biz.course.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.course.domain.adapt.api.OrderPayApi;
import com.newzkl.platform.base.biz.course.domain.adapt.api.OrderPayCommand;
import com.newzkl.platform.base.biz.course.domain.adapt.api.PayResultDTO;
import com.newzkl.platform.base.biz.finance.facade.PayFacade;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderPayReq;
import com.newzkl.platform.base.common.ddd.facade.PayBaseResult;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PaymentEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * {@code OrderPayApi} 的跨域实现
 *
 * <p>经 {@link PayFacade} 调 biz-finance 支付能力, 对等旧
 * {@code @DubboReference IOrderPayApi.orderPay}: Base 当前为单体, facade 实现同上下文,
 * 直接按接口注入即可; 将来拆服务时改为远程 consumer, 本类与领域层零改动</p>
 *
 * <p>消费方约定 (见 {@link PayResultDTO}): qrCode/payInfo 按支付场景二选一非空即拉起成功
 * (微信=小程序走 payInfo, 扫码走 qrCode)</p>
 *
 * @author KC
 */
@Slf4j
@Component("courseOrderPayApi")
public class OrderPayApiImpl implements OrderPayApi {

    @RpcReference
    private PayFacade payFacade;

    @Override
    public PayResultDTO orderPay(OrderPayCommand command) {
        OrderPayReq req = new OrderPayReq();
        req.setOrderNo(command.getOrderNo());
        req.setConsumeType(EarningsEnum.ConsumeType.COURSE);
        req.setOrderAmount(Money.of(command.getOrderAmount()));
        req.setPayAmount(Money.of(command.getPayAmount()));
        req.setOrderInfo(command.getOrderInfo());
        req.setGoodsInfo(command.getGoodsInfo());
        req.setAccountId(command.getAccountId());
        req.setAccountName(command.getAccountName());
        req.setPayType(mapPayType(command.getPayType()));

        PayBaseResult result = payFacade.orderPay(req);

        // 微信=小程序支付返 payInfo, 扫码返 qrCode, 按渠道二选一
        PayResultDTO res = new PayResultDTO();
        res.setQrCode(result.getQrCode());
        res.setPayInfo(result.getPayInfo());
        log.info("课程订单支付拉起, orderNo={}, qrCode={}, payInfo={}",
                command.getOrderNo(), res.getQrCode(), res.getPayInfo());
        return res;
    }

    /**
     * 出站入参支付方式编码转 finance 支付枚举
     *
     * @param code 1-微信 2-支付宝
     * @return 对应枚举
     */
    private static PaymentEnum.PayType mapPayType(Integer code) {
        return switch (code) {
            case 1 -> PaymentEnum.PayType.WX;
            case 2 -> PaymentEnum.PayType.ALIPAY;
            default -> null;
        };
    }
}
