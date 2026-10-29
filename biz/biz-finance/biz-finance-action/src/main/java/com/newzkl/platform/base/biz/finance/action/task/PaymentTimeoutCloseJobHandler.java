package com.newzkl.platform.base.biz.finance.action.task;

import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 支付单超时关闭 job
 *
 * <p>扫已到取消时刻的待支付支付单, 逐笔查汇付状态: 成功或处理中不关闭;
 * 失败或初始才关闭, 查询失败留待下轮。</p>
 *
 * <p>取消时刻由支付单落库时按 {@code create_time + platform.fi.payment.cancel-minutes}
 * 预写, 本 job 参数不再生效 —— 调 TTL 请改 Nacos 配置, 改 job 参数无效。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentTimeoutCloseJobHandler {

    /**
     * job 成功返回码
     */
    private static final String SUCCESS = "SUCCESS";

    private final CashPayService cashPayService;

    /**
     * 关闭已到取消时刻的待支付支付单
     *
     * @param param job 参数, 已废弃; 取消时刻取自支付单自身, 该参数被忽略
     * @return 执行结果
     */
    @XxlJob("paymentTimeoutClose")
    public ReturnT<String> paymentTimeoutClose(String param) {
        int closed = cashPayService.closeTimeoutPayments();
        log.info("支付单超时关闭完成, 本轮回写 {} 笔", closed);
        return new ReturnT<>(SUCCESS);
    }
}
