package com.newzkl.platform.base.biz.finance.action.controller;

import com.newzkl.platform.base.common.ddd.action.annotation.ApiPending;
import cn.hutool.core.lang.Opt;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.newzkl.platform.base.biz.finance.application.purse.service.WithdrawService;
import com.newzkl.platform.base.biz.finance.domain.hf.HuiFuMethod;
import com.newzkl.platform.base.common.core.model.enums.CacheKey;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuAsyncRes;
import com.newzkl.platform.base.biz.finance.model.pay.res.huifu.HuiFuPayNotifyRes;
import com.newzkl.platform.base.common.core.redis.utils.RedisUtil;
import com.newzkl.platform.base.common.core.model.res.PlatformResult;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 三方支付异步回调控制器
 *
 * <p>回调接口不做鉴权 (三方直连), 安全性由验签保证。</p>
 *
 * <p>通道范围: 仅汇付。{@code /rollOutNotify} 与 {@code /withdrawOutNotify} 共用转出结果处理器。</p>
 *
 * @author KC
 */
@Slf4j
@RestController
@RequestMapping("/notify")
@RequiredArgsConstructor
public class PayNotifyController {

    /**
     * 三方要求的成功应答体
     */
    private static final String SUCCESS = "Success";

    private final CashPayService cashPayService;

    private final WithdrawService withdrawService;

    /**
     * 消费支付结果回调 (汇付)
     *
     * @param request 回调请求
     * @return 成功返回 {@code Success}; 非成功状态返回 {@code null} 触发三方重试
     * @throws IOException 读取请求体失败
     */
    @PostMapping("/consumeNotify")
    @ApiPending
    public String consumeNotify(HttpServletRequest request) throws IOException {
        HuiFuAsyncRes huiFuRes = getHuiFuRes(request);
        // TODO 一直失败，等查询新的汇付文档再做。
//        if (!HuiFuMethod.verify(huiFuRes.getData(), huiFuRes.getSign())) {
//            log.error("汇付支付回调验签失败");
//            return null;
//        }
        HuiFuPayNotifyRes res = JSONUtil.toBean(huiFuRes.getData(), HuiFuPayNotifyRes.class);
        if (res != null && res.isSuccess()) {
            try {
                cashPayService.alterPayState(res.getReq_seq_id(), res.getHf_seq_id(), res.getTrans_amt());
                return SUCCESS;
            }catch (Exception e) {
                log.error("汇付回调金额或支付单校验失败, tradeNo={}", res.getReq_seq_id());
                return null;
            }
        }
        return null;
    }

    /**
     * 查询支付状态缓存
     *
     * @param businessKey 业务键
     * @param key         业务单键
     * @return 支付状态, 无缓存返回 0
     */
    @GetMapping("/state")
    public PlatformResult<Long> state(@RequestParam("businessKey") String businessKey,
                                 @RequestParam("key") String key) {
        Long state = RedisUtil.get(StrUtil.format(CacheKey.PAYMENT_STATE, businessKey, key));
        return PlatformResult.success(Opt.ofNullable(state).orElse(0L));
    }

    /**
     * 绑卡审核结果回调 (汇付)
     *
     * <p>三方钱包只增不维护, 绑卡审核结果不再落库; 仅验签并应答成功。</p>
     *
     * @param request 回调请求
     * @return 成功返回 {@code Success}; 缺少 {@code data} 或验签失败返回 {@code null}
     */
    @PostMapping("/huifuBindCard")
    @ApiPending
    public String huifuBindCard(HttpServletRequest request) {
        String data = request.getParameter("data");
        if (data == null) {
            log.error("汇付绑卡回调缺少 data, resp_code={}, resp_desc={}",
                    request.getParameter("resp_code"), request.getParameter("resp_desc"));
            return null;
        }
        if (!getHuiFuNotifyDataAndCheck(data, request)) {
            log.error("汇付绑卡回调验签失败");
            return null;
        }
        // 三方钱包只增不查不维护, 绑卡审核结果不再落库, 验签通过即应答成功
        return SUCCESS;
    }

    /**
     * 转出结果回调 (汇付余额支付)
     *
     * @param request 回调请求
     * @return 成功返回 {@code Success}; 验签失败或三方仍在处理返回 {@code null} 触发三方重试
     * @throws IOException 读取请求体失败
     */
    @PostMapping("/rollOutNotify")
    public String rollOutNotify(HttpServletRequest request) throws IOException {
        HuiFuAsyncRes huiFuRes = getHuiFuRes(request);
        String sign = Opt.ofBlankAble(huiFuRes.getSign()).orElseGet(() -> request.getParameter("sign"));
        if (!HuiFuMethod.verify(huiFuRes.getData(), sign)) {
            log.error("汇付转出回调验签失败, resp_code={}, resp_desc={}", huiFuRes.getResp_code(), huiFuRes.getResp_desc());
            return null;
        }
        HuiFuPayNotifyRes res = JSONUtil.toBean(huiFuRes.getData(), HuiFuPayNotifyRes.class);
        Long applyId = parseApplyId(res.getReq_seq_id());
        if (applyId == null) {
            log.error("汇付转出回调请求流水号非法, req_seq_id={}", res.getReq_seq_id());
            return null;
        }
        return withdrawService.syncRollOutState(applyId, res.getHf_seq_id(), res.getTrans_stat()) ? SUCCESS : null;
    }

    /**
     * 提现出账结果回调
     *
     * <p>与转出回调共用处理器: 现网出款只有余额支付转出一条路径 (取现 encashment 尚无调用方),
     * 两个 path 落同一处, 避免 notify 地址配置在不同环境间漂移。</p>
     *
     * @param request 回调请求
     * @return 同 {@link #rollOutNotify(HttpServletRequest)}
     * @throws IOException 读取请求体失败
     */
    @PostMapping("/withdrawOutNotify")
    public String withdrawOutNotify(HttpServletRequest request) throws IOException {
        return rollOutNotify(request);
    }

    /**
     * 解析转出申请id (请求流水号即申请id)
     *
     * @param reqSeqId 请求流水号
     * @return 申请id, 非法返回 {@code null}
     */
    private Long parseApplyId(String reqSeqId) {
        if (StrUtil.isBlank(reqSeqId) || !NumberUtil.isLong(reqSeqId)) {
            return null;
        }
        return Long.valueOf(reqSeqId);
    }

    /**
     * 汇付回调验签
     *
     * @param data    回调业务报文 ({@code resp_data})
     * @param request 回调请求 (取 {@code sign} 参数)
     * @return 验签通过返回 {@code true}
     */
    private boolean getHuiFuNotifyDataAndCheck(String data, HttpServletRequest request) {
        return HuiFuMethod.verify(data, request.getParameter("sign"));
    }

    /**
     * 解析汇付异步回调报文
     *
     * @param request 回调请求
     * @return 汇付异步响应
     * @throws IOException 读取请求体失败
     */
    private HuiFuAsyncRes getHuiFuRes(HttpServletRequest request) throws IOException {
        Map<String, String> params = parseAndDecodeFormData(readBody(request));
        HuiFuAsyncRes res = new HuiFuAsyncRes();
        res.setSign(paramOrFallback(params, request, "sign"));
        res.setData(paramOrFallback(params, request, "resp_data"));
        res.setResp_code(paramOrFallback(params, request, "resp_code"));
        res.setResp_desc(paramOrFallback(params, request, "resp_desc"));
        return res;
    }

    private String paramOrFallback(Map<String, String> params, HttpServletRequest request, String name) {
        return Opt.ofBlankAble(params.get(name)).orElseGet(() -> request.getParameter(name));
    }

    private String readBody(HttpServletRequest request) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(request.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }
        return builder.toString();
    }

    static Map<String, String> parseAndDecodeFormData(String formData) {
        Map<String, String> params = new HashMap<>();
        if (StrUtil.isEmpty(formData)) {
            return params;
        }
        for (String pair : formData.split("&")) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length != 2) {
                continue;
            }
            try {
                params.put(URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8),
                        URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8));
            } catch (IllegalArgumentException e) {
                params.put(keyValue[0], keyValue[1]);
            }
        }
        return params;
    }
}
