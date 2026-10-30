package com.newzkl.platform.base.biz.finance.domain.hf;


import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.EnumUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.PlatformException;
import com.newzkl.platform.base.common.ddd.model.constant.FinanceErrorCode;
import com.newzkl.platform.base.biz.finance.model.pay.req.huifu.*;
import com.newzkl.platform.base.biz.finance.model.pay.res.TradeBaseRes;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.*;
import com.newzkl.platform.base.biz.finance.model.purse.req.huifu.HuiFuBindCardReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.huifu.HuiFuEntUserOpenAccountReq;
import com.newzkl.platform.base.biz.finance.model.purse.req.huifu.HuiFuUserOpenAccountReq;
import com.newzkl.platform.base.biz.finance.model.purse.res.huifu.AccountBindSyncRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.huifu.OpenAccountRes;
import com.newzkl.platform.base.biz.finance.model.purse.res.huifu.TripartiteAccountBaseRes;
import com.newzkl.platform.base.biz.finance.model.support.TripartiteBaseRes;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.facade.OrderConfigVO;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.HuifuEnum;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.HuiFuNotifyEnum;
import com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.HuiFuProperties;

import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.spring.SecurityContextHolder;
import com.newzkl.platform.base.common.ddd.utils.BizUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BiConsumer;

import static com.newzkl.platform.base.biz.finance.domain.hf.AmountReq.*;
import static com.newzkl.platform.base.biz.finance.domain.hf.AmountRes.*;
import static com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.HuiFuProperties.publicKey;
import static com.newzkl.platform.base.common.ddd.model.properties.FinanceProperties.HuiFuProperties.sysId;

/**
 * 汇付工具类
 * 1、静态化 + 防腐层
 * 2、加签验签
 */
@Slf4j
@Component
public class HuiFuMethod {

    private static final String ALGORITHM = "RSA";
    private static final String SUB_ALGORITHM = "SHA256WithRSA";
    /**
     * 汇付交易状态: 成功
     */
    public static final String TRANS_STAT_SUCCESS = "S";
    /**
     * 汇付交易状态: 失败
     */
    public static final String TRANS_STAT_FAIL = "F";
    /**
     * 汇付交易状态: 处理中
     */
    public static final String TRANS_STAT_PROCESSING = "P";
    /**
     * 汇付交易状态: 初始
     */
    public static final String TRANS_STAT_INIT = "I";
    private static HuiFuApi api;

    /**
     * 汇付聚合正扫
     * 场景1-台牌码：用户通过扫描聚合静态二维码，输入订单金额完成支付操作
     * 场景2-公众号/小程序商城：用户通过公众号/小程序下单，输入密码完成支付操作。
     * 场景3-商户根据用户选择支付方式，调用该接口生成支付宝/银联/数字人民币，用户使用对应app下“扫一扫”完成支付操作。
     *
     * @param request
     * @return
     * @throws Exception
     */
    public static HuiFuPayRes pay(HuiFuPayReq request) {
        // 充值类单笔上下限复核: 入口 (PayOrderController / CashPayService) 已按字典 ORDER_CONFIG 校验,
        // 拉起三方前用同一份配置再兜一次 (未透传则回退默认 1~100000 元)
        assertRechargeAmountInRange(request.getConsumeType(), request.getPayAmount(),
                request.getRechargeMinAmount(), request.getRechargeMaxAmount());
        log.info("请求原始数据:{}", JSONUtil.toJsonStr(request));
        // 转化内部类
        PayReq req = new PayReq();
        req.setReq_seq_id(request.getTradeNo());
        req.setGoods_desc(request.getGoodsInfo());
        req.setTrade_type(EnumUtil.toString(request.getTradeType()));
        String amount = decorateAmount(request.getPayAmount());
        req.setTrans_amt(amount);
        req.setNotify_url(HuiFuProperties.getUrl(HuiFuNotifyEnum.pay));
        if (request.getTradeType() == HuifuEnum.HuiFuTradeType.T_MINIAPP) {
            PayReq.WxData wxData = new PayReq.WxData();
            wxData.setSub_appid(HuiFuProperties.wxAppId);
            wxData.setSub_openid(request.getWxOpenId());
            req.setWx_data(wxData);
        }
        PayRes res = api.pay(req);
        // 汇付以业务码表判定受理结果: 非成功码 (如 20000000 重复交易) 必须抛错,
        // 否则失败响应会被当作成功继续往下走, 前端拿到「带单号的失败结果」误判为已下单
        if (!res.isSuccess()) {
            throw new PlatformException(res.getResp_code(), res.getResp_desc());
        }
        // 转化业务类
        HuiFuPayRes huiFuPayRes = buildTradeRes(res, HuiFuPayRes.class);
        huiFuPayRes.setTradeType(request.getTradeType());
        huiFuPayRes.setQrCode(res.getQr_code());
        huiFuPayRes.setTradeNo(res.getTradeNo());
        huiFuPayRes.setTradeAmount(amountDecimal(amount));
        huiFuPayRes.setPayInfo(res.getPay_info());
        return huiFuPayRes;
    }

    /**
     * 充值类单笔金额上下限校验 (元口径, 含边界) — 使用默认上下限
     *
     * <p>等价 {@code assertRechargeAmountInRange(consumeType, payAmount, null, null)},
     * 默认 100 分 (1 元) ~ 10000000 分 (100000 元); 字典未读到时走此重载</p>
     *
     * @param consumeType 支付用途
     * @param payAmount   支付金额
     * @throws BusinessException 越界抛 RECHARGE_AMOUNT_OUT_OF_RANGE, 文案含当前上下限
     */
    public static void assertRechargeAmountInRange(EarningsEnum.ConsumeType consumeType, Money payAmount) {
        assertRechargeAmountInRange(consumeType, payAmount, null, null);
    }

    /**
     * 充值类单笔金额上下限校验 (Money 分值口径, 含边界)
     *
     * <p>仅约束 {@code RECHARGE}(渠道商采购金) 与 {@code SUPPLIER_RECHARGE}(供应商运营账户),
     * 其余消费类型 (商品/课程等) 不受充值阈值限制。上下限由调用方从字典
     * {@code DictEnum.Key.ORDER_CONFIG} 读取 {@code rechargeMinAmount}/{@code rechargeMaxAmount}
     * (字典单位: 分) 后以 {@link Money} 传入, 为空/空语义回退默认 100 分 (1 元) /
     * 10000000 分 (100000 元); 配置下界大于上界时按默认值兜底并告警。
     * 入口校验由 {@code PayOrderController} / {@code CashPayService#recharge} 执行,
     * 本方法同时作为拉起三方支付前的最后一道防线。</p>
     *
     * @param consumeType 支付用途
     * @param payAmount   支付金额
     * @param minAmount   单笔最低金额 (Money, 分), 可为 null
     * @param maxAmount   单笔最高金额 (Money, 分), 可为 null
     * @throws BusinessException 越界抛 RECHARGE_AMOUNT_OUT_OF_RANGE, 文案含当前上下限 (元)
     */
    public static void assertRechargeAmountInRange(EarningsEnum.ConsumeType consumeType, Money payAmount,
                                                   Money minAmount, Money maxAmount) {
        if (payAmount == null || consumeType == null || !consumeType.isRecharge()) {
            return;
        }
        Money min = Money.isNull(minAmount) ? OrderConfigVO.DEFAULT_RECHARGE_MIN_AMOUNT : minAmount;
        Money max = Money.isNull(maxAmount) ? OrderConfigVO.DEFAULT_RECHARGE_MAX_AMOUNT : maxAmount;
        if (min.getCent() > max.getCent()) {
            // 配置写反不能把充值整个锁死: 告警并按默认区间兜底
            log.warn("[finance][recharge] 字典 ORDER_CONFIG 充值上下限配置异常(minCent={}, maxCent={}), 回退默认 {}~{} 分",
                    min.getCent(), max.getCent(),
                    OrderConfigVO.DEFAULT_RECHARGE_MIN_AMOUNT.getCent(),
                    OrderConfigVO.DEFAULT_RECHARGE_MAX_AMOUNT.getCent());
            min = OrderConfigVO.DEFAULT_RECHARGE_MIN_AMOUNT;
            max = OrderConfigVO.DEFAULT_RECHARGE_MAX_AMOUNT;
        }
        long amountCent = payAmount.getCent();
        if (amountCent < min.getCent() || amountCent > max.getCent()) {
            // 显式格式化: 文案须为「...须在1元至100000元之间」, 不经 ErrorCode varargs 二次包装
            ThrowsException.exception(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE.getCode(),
                    StrUtil.format(FinanceErrorCode.RECHARGE_AMOUNT_OUT_OF_RANGE.getMessage(),
                            plainYuan(min.getCent()), plainYuan(max.getCent())));
        }
    }

    /**
     * 金额分转纯字符串元 (避免 BigDecimal 科学计数法出现在提示文案)
     *
     * @param cent 金额 (分)
     * @return 元字符串, 如 100000
     */
    private static String plainYuan(long cent) {
        return BigDecimal.valueOf(cent).movePointLeft(2).stripTrailingZeros().toPlainString();
    }

    /**
     * 主动查询支付单支付状态
     *
     * @param request
     * @return
     * @throws Exception
     */
    public static HuiFuPayStateRes payState(HuiFuPayStateReq request) {
        log.info("请求原始数据:{}", JSONUtil.toJsonStr(request));
        PayStateReq req = new PayStateReq();
        if (StrUtil.isNotBlank(request.getHuifuTradeNo())) {
            req.setOrg_hf_seq_id(request.getHuifuTradeNo());
        } else {
            req.setOrg_req_seq_id(request.getReqSeqId());
        }
        // 汇付查单必须带原交易请求日期, 缺此字段会按商户最近交易处理, 未支付单也会返 S
        req.setOrg_req_date(request.getReqDate());
        PayStateRes res = api.payState(req);
        // 转化业务类
        return buildRes(res, HuiFuPayStateRes.class);
    }

    /**
     * 汇付扫码交易关单
     *
     * @param request 关单请求
     * @return 关单结果 (transStat 关单状态, orgTransStat 原交易状态)
     */
    public static HuiFuPayCloseRes close(HuiFuPayCloseReq request) {
        log.info("请求原始数据:{}", JSONUtil.toJsonStr(request));
        CloseReq req = new CloseReq();
        req.setOrg_req_date(request.getOrgReqDate());
        req.setOrg_req_seq_id(request.getOrgReqSeqId());
        CloseRes res = api.close(req);
        // 转化业务类
        return buildRes(res, HuiFuPayCloseRes.class);
    }

    /**
     * 汇付扫码交易原路退款
     * 交易发生之后一段时间内，由于用户或者商户的原因需要退款时，商户可以通过本接口将支付款退还给用户，退款成功资金将原路返回
     *
     * @param request
     * @return
     * @throws Exception
     */
    public static HuiFuRefundRes refund(HuiFuRefundReq request) {
        log.info("请求原始数据:{}", JSONUtil.toJsonStr(request));
        // 转化内部类
        RefundReq req = new RefundReq();
        req.setReq_seq_id(request.getSellAfterOrderNo());
        req.setOrg_req_seq_id(request.getTradeNo());
        String reqDate = dateStr(request.getTradeDate());
        req.setOrg_req_date(reqDate);
        String amount = decorateAmount(request.getRefundAmount());
        req.setOrd_amt(amount);
        req.setNotify_url(HuiFuProperties.getUrl(HuiFuNotifyEnum.refund));

        RefundRes res = api.refund(req);
        // 转化业务类
        HuiFuRefundRes huiFuRefundRes = buildTradeRes(res, HuiFuRefundRes.class);
        huiFuRefundRes.setTradeDate(reqDate);
        huiFuRefundRes.setTripartiteNo(res.getThirdTradeNo());
        huiFuRefundRes.setActualRefundAmount(amountDecimal(res.getActual_ref_amt()));
        huiFuRefundRes.setTradeAmount(amountDecimal(res.getOrd_amt()));
        huiFuRefundRes.setTradeFinishTime(res.getTrans_finish_time());

        return huiFuRefundRes;
    }

    /**
     * 汇付扫码交易退款查询
     *
     * <p>退款接口返回处理中或未收到状态时, 按退款全局流水号查询退款实际结果
     *
     * @param thirdTradeNo 汇付退款全局流水号
     * @return 退款结果, 实际退款状态以 trans_stat 为准
     */
    public static HuiFuRefundRes refundQuery(String thirdTradeNo) {
        log.info("退款查询原始数据:{}", thirdTradeNo);
        RefundQueryReq req = new RefundQueryReq();
        req.setOrg_hf_seq_id(thirdTradeNo);
        RefundQueryRes res = api.refundQuery(req);
        return buildRes(res, HuiFuRefundRes.class);
    }

    /**
     *
     * 汇付取现
     *
     * @param request
     * @return
     * @throws Exception
     */
    public static HuiFuWithdrawRes withdraw(HuiFuWithdrawReq request) {
        log.info("请求原始数据:{}", JSONUtil.toJsonStr(request));

        // 转化内部类
        WithdrawReq req = new WithdrawReq();
        req.setInto_acct_date_type(HuiFuProperties.settleCycle);
        req.setToken_no(request.getTokenNo());
        req.setReq_seq_id(idStr(request.getWithdrawId()));
        String amount = decorateAmount(request.getWithdrawAmount());
        req.setCash_amt(amount);
        req.setNotify_url(HuiFuProperties.getUrl(HuiFuNotifyEnum.withdraw));

        WithdrawRes res = api.withdraw(req);
        // 转化业务类
        HuiFuWithdrawRes huiFuWithdrawRes = buildTradeRes(res, HuiFuWithdrawRes.class);
        huiFuWithdrawRes.setTradeAmount(amountDecimal(amount));
        return huiFuWithdrawRes;
    }

    /**
     * 汇付代发 (走余额支付, 根据设置的用户结算周期, 来自动结算钱)
     *
     * @param request
     * @return
     * @throws Exception
     */
    public static HuiFuRollOutRes rollOut(HuiFuRollOutReq request) {
        log.info("请求原始数据:{}", JSONUtil.toJsonStr(request));

        // 转化内部类
        RollOutReq req = new RollOutReq();
        req.setReq_seq_id(idStr(request.getRollOutId()));
        req.setOut_huifu_id(HuiFuProperties.sysId);
        req.setHuifu_id(request.getHuifuId());
        String amount = decorateAmount(request.getApplyAmount());
        req.setOrd_amt(amount);
        req.setNotify_url(HuiFuProperties.getUrl(HuiFuNotifyEnum.withdraw));
        // 非生产金额被 decorateAmount 降级, 真实金额写进 remark 供汇付侧对账
        if (SecurityContextHolder.isDev() && request.getApplyAmount() != null
                && !amount.equals(request.getApplyAmount().getAmount().toPlainString())) {
            req.setRemark("真实转出金额:" + request.getApplyAmount().getAmount().toPlainString());
        }

        List<RollOutReq.AcctInfo> acctInfos = new ArrayList<>();
        RollOutReq.AcctInfo acctInfo = new RollOutReq.AcctInfo();
        acctInfos.add(acctInfo);
        acctInfo.setHuifu_id(req.getHuifu_id());
        acctInfo.setDiv_amt(amount);
        RollOutReq.AcctSplitBunch acctSplitBunch = new RollOutReq.AcctSplitBunch(acctInfos);
        req.setAcct_split_bunch(acctSplitBunch);

        RollOutRes res = api.rollout(req);
        // 转化业务类
        HuiFuRollOutRes huiFuRollOutRes = buildTradeRes(res, HuiFuRollOutRes.class);
        huiFuRollOutRes.setTradeAmount(amountDecimal(res.getOrd_amt()));
        huiFuRollOutRes.setTradeFinishTime(res.getTrans_finish_time());

        return huiFuRollOutRes;
    }

    /**
     * 汇付余额支付查询 (查转出进度)
     *
     * @param request 查询请求
     * @return 交易状态见 {@code transStat}, 以汇付返回为准
     */
    public static HuiFuRollOutRes rollOutQuery(HuiFuRollOutQueryReq request) {
        log.info("转出查询原始数据:{}", JSONUtil.toJsonStr(request));

        RollOutQueryReq req = new RollOutQueryReq();
        req.setHuifu_id(request.getHuifuId());
        req.setOrg_req_date(request.getOrgReqDate());
        req.setOrg_req_seq_id(request.getOrgReqSeqId());
        req.setOrg_hf_seq_id(request.getOrgHfSeqId());

        RollOutRes res = api.rollOutQuery(req);
        HuiFuRollOutRes queryRes = buildTradeRes(res, HuiFuRollOutRes.class);
        queryRes.setTradeAmount(amountDecimal(res.getOrd_amt()));
        queryRes.setTradeFinishTime(res.getTrans_finish_time());
        return queryRes;
    }

    /**
     * 汇付企业开户
     *
     * @param request
     * @return
     * @throws Exception
     */
    public static OpenAccountRes entOpenAccount(HuiFuEntUserOpenAccountReq request) {
        log.info("请求原始数据:{}", JSONUtil.toJsonStr(request));
        AccountReq.EntUserEnterReq req = buildEntEnterReq(request);
        AccountRes.OpenAccountRes res = api.entOpenAccount(req);

        OpenAccountRes result = buildAccountRes(res, OpenAccountRes.class);
        return result;
    }

    @NonNull
    private static AccountReq.EntUserEnterReq buildEntEnterReq(HuiFuEntUserOpenAccountReq request) {
        return buildReq(request, new AccountReq.EntUserEnterReq(), (accountReq, req) -> {
            req.setReg_name(accountReq.getEntName());
            req.setLicense_code(accountReq.getLicenseCode());
            req.setLicense_validity_type(accountReq.getLicenseValidType());
            req.setLicense_begin_date(accountReq.getLicenseBeginDate());
            req.setLicense_end_date(accountReq.getLicenseEndDate());
            req.setReg_prov_id(accountReq.getEntProvCode());
            req.setReg_area_id(accountReq.getEntAreaCode());
            req.setReg_district_id(accountReq.getEntRegionCode());
            req.setReg_detail(accountReq.getEntAddress());
            req.setLegal_name(accountReq.getLegalName());
            req.setLegal_cert_type(accountReq.getLegalCertType());
            req.setLegal_cert_no(accountReq.getLegalCertNo());
            req.setLegal_cert_validity_type(accountReq.getLegalCertValidType());
            req.setLegal_cert_begin_date(accountReq.getLegalCertBeginDate());
            req.setLegal_cert_end_date(accountReq.getLegalCertEndDate());
            req.setContact_name(accountReq.getContactName());
            req.setContact_mobile(accountReq.getContactMobile());
        });

    }

    /* ----------------------------------------- 业务方法 ------------------------------------------ */

    /**
     * 用户汇付开户
     *
     * @param request
     * @return
     * @throws Exception
     */
    public static OpenAccountRes userOpenAccount(HuiFuUserOpenAccountReq request) {
        log.info("请求原始数据:{}", JSONUtil.toJsonStr(request));

        AccountReq.UserEnterReq req = buildEnterReq(request);
        AccountRes.OpenAccountRes res = api.userOpenAccount(req);

        OpenAccountRes result = buildAccountRes(res, OpenAccountRes.class);
        return result;
    }

    private static AccountReq.UserEnterReq buildEnterReq(HuiFuUserOpenAccountReq request) {
        return buildReq(request, new AccountReq.UserEnterReq(), (accountReq, req) -> {
            req.setName(accountReq.getName());
            req.setCert_type(accountReq.getCertType());
            req.setCert_no(accountReq.getCertNo());
            req.setCert_validity_type(accountReq.getCertValidType());
            req.setCert_begin_date(accountReq.getCertBeginDate());
            req.setCert_end_date(accountReq.getCertEndDate());
            req.setMobile_no(accountReq.getMobile());
        });
    }

    /**
     * 用户汇付绑卡
     * @param request
     * @return
     * @throws Exception
     */
    public static AccountBindSyncRes userBindCard(HuiFuBindCardReq request) {
        log.info("请求原始数据:{}", JSONUtil.toJsonStr(request));

        AccountReq.EnterCardReq req = buildBindCardSyncReq(request);
        AccountRes.AccountBindSyncRes res = api.bindCard(req);

        AccountBindSyncRes result = buildAccountRes(res, AccountBindSyncRes.class);
        return result;
    }

    @NonNull
    private static AccountReq.EnterCardReq buildBindCardSyncReq(HuiFuBindCardReq request) {
        AccountReq.EnterCardReq req = new AccountReq.EnterCardReq();

        TransferUtils.transfer(request, () -> req,
                null, CopyOptions.create().setFieldNameEditor(StrUtil::toUnderlineCase));

        req.setUpper_huifu_id(sysId);
        req.setAsync_return_url(HuiFuProperties.getUrl(HuiFuNotifyEnum.bindCard));

        // 结算信息
        AccountReq.SettleConfig settleConfig = new AccountReq.SettleConfig();
        settleConfig.setSettle_cycle(HuiFuProperties.settleCycle);
        req.setSettle_config(settleConfig);

        // 卡信息
        AccountReq.CardInfo cardInfo = new AccountReq.CardInfo();
        cardInfo.setCard_type(request.getCardType());

        cardInfo.setCard_no(request.getCardNo());
        cardInfo.setCard_name(request.getCardName());
        cardInfo.setProv_id(request.getBankProvCode());
        cardInfo.setArea_id(request.getBankAreaCode());
        cardInfo.setBranch_code(request.getBranchCode());
        // 固定身份证类型
        cardInfo.setCert_type("00");
        cardInfo.setCert_no(request.getCertNo());
        cardInfo.setCert_validity_type(request.getCertValidType());
        cardInfo.setCert_validity_type(request.getCertValidType());
        cardInfo.setCert_begin_date(request.getCertBeginDate());
        cardInfo.setCert_end_date(request.getCertEndDate());
        req.setCard_info(cardInfo);

        AccountReq.CashConfig cashConfig = new AccountReq.CashConfig();
        cashConfig.setCash_type(HuiFuProperties.settleCycle);
        cashConfig.setFix_amt("0.00");
        req.setCash_config(CollUtil.newArrayList(cashConfig));

        return req;
    }

    /* ----------------------------------------- 功能方法 ------------------------------------------ */

    public static String sign(String data) {
        if (StrUtil.isBlank(HuiFuProperties.privateKey)) {
            throw new PlatformException(BaseErrorCode.EXECUTE, "汇付商户私钥未配置, 无法加签");
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(HuiFuProperties.privateKey);
            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(bytes);
            KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
            PrivateKey privateKey = keyFactory.generatePrivate(keySpec);
            Signature signature = Signature.getInstance(SUB_ALGORITHM);
            signature.initSign(privateKey);
            signature.update(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature.sign());
        } catch (Exception e) {
            log.error("汇付加签失败", e);
            throw new PlatformException(BaseErrorCode.EXECUTE, "汇付加签失败");
        }
    }

    public static boolean verify(String data, String sign) {
        if (StrUtil.isBlank(publicKey)) {
            log.error("汇付平台公钥未配置, 验签直接失败");
            return false;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(publicKey);
            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(bytes);
            KeyFactory keyFactory = KeyFactory.getInstance(ALGORITHM);
            PublicKey publicKey = keyFactory.generatePublic(keySpec);
            Signature signature = Signature.getInstance(SUB_ALGORITHM);
            signature.initVerify(publicKey);
            signature.update(data.getBytes(StandardCharsets.UTF_8));
            return signature.verify(Base64.getDecoder().decode(sign));
        } catch (Exception e) {
            log.error("汇付验签失败", e);
            return false;
        }
    }

    /**
     * 装饰金额
     */
    public static String decorateAmount(Money money) {
        if (money == null) {
            return "0.01";
        }
        BigDecimal amount = money.getAmount();
        // 非生产走逻辑
        if (SecurityContextHolder.isDev()) {
            // 阶梯下降,直到小于1元 (判断价格是否正确)
            if (HuiFuProperties.devDecorateMode == 1) {
                Double decimal = stepDownAmount(amount.doubleValue());
                return String.format("%.2f", decimal);
            } else if (HuiFuProperties.devDecorateMode == 0) {
                return "0.01";
            }
        }
        return amount.toString();
    }

    private static Double stepDownAmount(Double amount) {
        if (amount >= 100) {
            return stepDownAmount(amount / 10);
        }
        return amount;
    }

    /**
     * 构建基础交易类
     */
    private static <T extends TradeBaseRes> T buildTradeRes(TradeRes res, Class<T> clazz) {
        T result = buildRes(res, clazz);
        result.setTripartiteNo(res.getThirdTradeNo());
        return result;
    }

    /**
     * 构建基础账号类
     */
    private static <T extends TripartiteAccountBaseRes> T buildAccountRes(AccountRes.UserRes res, Class<T> clazz) {
        return buildRes(res, clazz);
    }

    /**
     * 构建基础交易类
     */
    private static <T extends TripartiteBaseRes> T buildRes(Base.Res res, Class<T> clazz) {
        T result = TransferUtils.transfer(res, () -> ReflectUtil.newInstance(clazz), CopyOptions.create().setFieldNameEditor(StrUtil::toCamelCase));
        return result.build();
    }

    /**
     * 构建基础交易类
     */
    private static <A, T extends Base.Req> T buildReq(A request, T req, BiConsumer<A, T> biConsumer) {
        return TransferUtils.transfer(request, () -> req, biConsumer, CopyOptions.create().setFieldNameEditor(StrUtil::toUnderlineCase));
    }


    /**
     * 将时间转化为汇付时间
     */
    private static String dateStr(LocalDateTime date) {
        return DateUtil.date(date).toString("yyyyMMdd");
    }

    /**
     * 将id转化为汇付字符串
     */
    private static String idStr(Long id) {
        return StrUtil.toStringOrEmpty(id);
    }

    /**
     * 字符串转double
     */
    private static Double amountDecimal(String amount) {
        return NumberUtil.toBigDecimal(amount).doubleValue();
    }

    @Autowired
    public void setHuiFuApi(HuiFuApi huiFuApi) {
        HuiFuMethod.api = huiFuApi;
    }

    /**
     * 递归字典序排序 JSON 字符串
     *
     * <p>汇付加签要求参数按 key 升序排列后再签名, 此方法基于 TreeMap 对 JSON 做深度排序,
     * 保证嵌套对象与数组内的对象同样有序。</p>
     *
     * @param sourceJson 原始 JSON 字符串
     * @param maxLayer   数组最大嵌套层级, 超出抛参数异常; 传 0 不限制
     * @param needLoop   是否对嵌套对象递归排序
     * @return 排序后的 JSON 字符串, 入参为空时返回空串
     */
    public static String loopSort4JsonString(String sourceJson, int maxLayer, boolean needLoop) {
        if (StrUtil.isBlank(sourceJson)) {
            return "";
        }

        TreeMap<String, Object> m = JSONObject.parseObject(sourceJson, TreeMap.class);
        if (maxLayer > 0) {
            for (Map.Entry<String, Object> entry : m.entrySet()) {
                int layer = 0;
                if (entry.getValue() instanceof JSONArray array) {
                    ++layer;
                    sortJsonArray(array, layer, maxLayer);
                }
            }
        }
        if (needLoop && MapUtil.isNotEmpty(m)) {
            List<Map.Entry<String, Object>> handleMapList = m.entrySet().stream()
                    .filter(it -> it.getValue() instanceof JSONObject).toList();

            if (CollUtil.isNotEmpty(handleMapList)) {
                for (Map.Entry<String, Object> map : handleMapList) {
                    String sortJson = loopSort4JsonString(JSON.toJSONString(map.getValue()), maxLayer + 1, needLoop);
                    map.setValue(sortJson);
                }
            }
        }

        return JSON.toJSONString(m);
    }

    private static void sortJsonArray(JSONArray array, int layer, int maxLayer) {
        ThrowsException.isTrue(layer >= maxLayer, BaseErrorCode.PARAM, "JSON嵌套层级超出限制");
        for (int i = 0; i < array.size(); ++i) {
            JSONArray nested;
            if (array.get(i) instanceof JSONArray) {
                nested = (JSONArray) array.get(i);
                ++layer;
                sortJsonArray(nested, layer, maxLayer);
            } else if (!(array.get(i) instanceof Comparable)) {
                Map map = JSON.parseObject(array.get(i).toString(), TreeMap.class);
                array.set(i, map);
                for (Object o : map.entrySet()) {
                    Map.Entry entry = (Map.Entry) o;
                    if (entry.getValue() instanceof JSONArray) {
                        nested = (JSONArray) entry.getValue();
                        ++layer;
                        sortJsonArray(nested, layer, maxLayer);
                    }
                }
            }
        }
    }

}
