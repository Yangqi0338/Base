package com.newzkl.platform.base.biz.finance.domain.hf;

import cn.hutool.core.util.EnumUtil;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuPayCloseReq;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuPayReq;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.HuiFuPayStateReq;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayRes;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayStateRes;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * 平台单号, 前端表现为「报错却像已下单」。本测试锁定两点:</p>
 *
 * <p>① 真正失败码必须抛 {@link PlatformException} 并原样带出汇付错误码与描述;
 * ② 受理成功码有<b>两个</b> —— {@code 00000000}(处理成功) 与 {@code 00000100}(交易正在处理中),
 * 后者不得误判为失败。曾因 {@code BizResCode.isSuccess} 只认 {@code 00000000} 导致正常下单整笔回滚:
 * 汇付侧订单已建、{@code pay_info} 已下发, 我方却抛异常, 用户既看不到支付参数也丢了凭证。</p>
 *
 * <p>③ {@code isSuccess} 只回答「请求是否被受理」, 不回答「交易是否成功」;
 * 资金到账仍须判 {@code trans_stat=S}。</p>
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
    @DisplayName("下单成功: resp_code=00000100 属受理成功, 不得抛错, 且 respState 置 YES")
    void returnWhenOrderCreated() {
        // 汇付 jspay 正常下单的真实形态: resp_desc=下单成功, trans_stat=P (待用户支付)
        when(api.pay(any())).thenReturn(payRes("00000100", "下单成功",
                null, "{\"package\":\"prepay_id=wx123\"}"));

        HuiFuPayRes res = HuiFuMethod.pay(payReq(HuifuEnum.HuiFuTradeType.T_MINIAPP));

        assertNotNull(res, "00000100 是下单成功码, 不能抛错导致整笔回滚");
        assertTrue(res.isSuccess(), "respState 必须为 YES, 否则前端按失败处理");
        assertEquals("{\"package\":\"prepay_id=wx123\"}", res.getPayInfo());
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

    @Test
    @DisplayName("码表语义: 00000000 与 00000100 均属受理成功, 其余为失败")
    void isSuccessCoversProcessing() {
        assertTrue(HuifuEnum.BizResCode.isSuccess("00000000"), "处理成功必须算受理成功");
        assertTrue(HuifuEnum.BizResCode.isSuccess("00000100"), "交易正在处理中同样算受理成功");
        assertFalse(HuifuEnum.BizResCode.isSuccess("20000000"), "重复交易是失败码");
        assertFalse(HuifuEnum.BizResCode.isSuccess("99999999"), "系统异常是失败码");
        assertFalse(HuifuEnum.BizResCode.isSuccess(null), "null 不得判成功");
    }

    @Test
    @DisplayName("查单: 使用汇付交易号时仍带原交易请求日期")
    void sendOrgReqDateWhenQueryByHuifuTradeNo() {
        when(api.payState(any())).thenReturn(new AmountRes.PayStateRes());
        HuiFuPayStateReq req = new HuiFuPayStateReq();
        req.setHuifuTradeNo("HF20261030001");
        req.setReqDate("20261030");

        HuiFuMethod.payState(req);

        ArgumentCaptor<AmountReq.PayStateReq> captor = ArgumentCaptor.forClass(AmountReq.PayStateReq.class);
        verify(api).payState(captor.capture());
        assertEquals("HF20261030001", captor.getValue().getOrg_hf_seq_id());
        assertEquals("20261030", captor.getValue().getOrg_req_date());
    }

    @Test
    @DisplayName("查单: trans_stat 原样映射, 不被 resp_code 成功态覆盖")
    void mapTransStatFromQueryData() {
        AmountRes.PayStateRes res = new AmountRes.PayStateRes();
        res.setResp_code("00000000");
        res.setTrans_stat("I");
        res.setAcct_stat("I");
        when(api.payState(any())).thenReturn(res);
        HuiFuPayStateReq req = new HuiFuPayStateReq();
        req.setHuifuTradeNo("HF20261030001");
        req.setReqDate("20261030");

        HuiFuPayStateRes out = HuiFuMethod.payState(req);

        assertEquals("I", out.getTransStat());
        assertEquals("I", out.getAcctStat());
    }

    @Test
    @DisplayName("关单: 带原交易请求日期与流水号")
    void sendCloseOriginalOrder() {
        when(api.close(any())).thenReturn(new AmountRes.CloseRes());
        HuiFuPayCloseReq req = new HuiFuPayCloseReq();
        req.setOrgReqDate("20261030");
        req.setOrgReqSeqId("P20261030001");

        HuiFuMethod.close(req);

        ArgumentCaptor<AmountReq.CloseReq> captor = ArgumentCaptor.forClass(AmountReq.CloseReq.class);
        verify(api).close(captor.capture());
        assertEquals("20261030", captor.getValue().getOrg_req_date());
        assertEquals("P20261030001", captor.getValue().getOrg_req_seq_id());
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
