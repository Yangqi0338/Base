package com.newzkl.platform.base.biz.finance.domain.hf;

import cn.hutool.core.util.EnumUtil;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@code HuiFuMethod.pay} 汇付受理结果校验测试
 *
 * <p>汇付以业务码表判定受理结果, 原实现拿到响应后不判 {@code resp_code} 就直接组装业务结果,
 * 于是失败响应 (如 {@code 20000000 重复交易}) 被当作成功返回, 而 {@code setTradeNo} 又填上了
 * 平台单号, 前端表现为「报错却像已下单」。本测试锁定: 非成功码必须抛 {@link PlatformException}
 * 且原样带出汇付的错误码与描述。</p>
 *
 * @author KC
 */
class HuiFuMethodRespCodeTest {

    private HuiFuApi api;

    @BeforeEach
    void setUpApi() {
        api = mock(HuiFuApi.class);
        new HuiFuMethod().setHuiFuApi(api);
    }

    @AfterEach
    void tearDown() {
        // 静态字段, 用完复位, 避免污染同 JVM 内的其他用例
        new HuiFuMethod().setHuiFuApi(null);
    }

    @Test
    @DisplayName("重复交易: resp_code=20000000 抛平台异常并带出汇付原文")
    void throwWhenDuplicateTrade() {
        when(api.pay(any())).thenReturn(payRes("20000000", "重复交易", null, null));

        PlatformException ex = assertThrows(PlatformException.class, () -> HuiFuMethod.pay(payReq()));

        assertEquals("20000000", ex.getCode());
        assertEquals("重复交易", ex.getMessage());
    }

    @Test
    @DisplayName("受理成功: resp_code=00000000 正常返回并回填凭证")
    void returnWhenAccepted() {
        when(api.pay(any())).thenReturn(payRes("00000000", "处理成功",
                "weixin://wxpay/bizpayurl?pr=abc", null));

        HuiFuPayRes res = HuiFuMethod.pay(payReq());

        assertNotNull(res);
        assertTrue(res.isSuccess());
        assertEquals("weixin://wxpay/bizpayurl?pr=abc", res.getQrCode());
        verify(api).pay(any());
    }

    @Test
    @DisplayName("受理成功: 小程序返回 pay_info 时原样透出")
    void returnPayInfoWhenMiniapp() {
        when(api.pay(any())).thenReturn(payRes("00000000", "处理成功",
                null, "{\"package\":\"prepay_id=wx123\"}"));

        HuiFuPayRes res = HuiFuMethod.pay(payReq(HuifuEnum.HuiFuTradeType.T_MINIAPP));

        assertTrue(res.isSuccess());
        assertEquals("{\"package\":\"prepay_id=wx123\"}", res.getPayInfo());
    }

    private AmountRes.PayRes payRes(String respCode, String respDesc, String qrCode, String payInfo) {
        AmountRes.PayRes res = new AmountRes.PayRes();
        res.setResp_code(respCode);
        res.setResp_desc(respDesc);
        res.setQr_code(qrCode);
        res.setPay_info(payInfo);
        res.setTrans_stat("I");
        res.setTrade_type(EnumUtil.toString(HuifuEnum.HuiFuTradeType.A_NATIVE));
        return res;
    }

    private HuiFuPayReq payReq() {
        return payReq(HuifuEnum.HuiFuTradeType.A_NATIVE);
    }

    private HuiFuPayReq payReq(HuifuEnum.HuiFuTradeType tradeType) {
        HuiFuPayReq req = new HuiFuPayReq();
        req.setTradeNo("T20261028001");
        req.setGoodsInfo("测试充值");
        req.setTradeType(tradeType);
        req.setPayAmount(Money.of("12.34"));
        req.setConsumeType(EarningsEnum.ConsumeType.RECHARGE);
        return req;
    }
}
