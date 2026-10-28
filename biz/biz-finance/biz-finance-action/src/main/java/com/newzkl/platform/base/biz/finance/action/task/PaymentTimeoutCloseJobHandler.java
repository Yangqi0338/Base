package com.newzkl.platform.base.biz.finance.action.task;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.finance.application.pay.service.CashPayService;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 支付单超时关闭 job
 *
 * <p>扫创建超过阈值的待支付支付单, 逐笔查汇付状态: 成功或处理中不关闭;
 * 失败或初始才关闭, 查询失败留待下轮。阈值取 job 参数, 单位分钟, 缺省 30。</p>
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

    /**
     * 默认超时分钟数
     */
    private static final int DEFAULT_TIMEOUT_MINUTES = 30;

    private final CashPayService cashPayService;

    /**
     * 关闭超时未支付的支付单
     *
     * @param param job 参数, 超时分钟数; 空或非法用默认值
     * @return 执行结果
     */
    @XxlJob("paymentTimeoutClose")
    public ReturnT<String> paymentTimeoutClose(String param) {
        int timeoutMinutes = resolveTimeoutMinutes(param);
        int closed = cashPayService.closeTimeoutPayments(timeoutMinutes);
        log.info("支付单超时关闭完成, 阈值 {} 分钟, 本轮回写 {} 笔", timeoutMinutes, closed);
        return new ReturnT<>(SUCCESS);
    }

    /**
     * 解析超时分钟数
     *
     * @param param job 参数
     * @return 正整数分钟数, 缺省或非法时返回默认值
     */
    private int resolveTimeoutMinutes(String param) {
        if (StrUtil.isBlank(param)) {
            return DEFAULT_TIMEOUT_MINUTES;
        }
        try {
            int minutes = Integer.parseInt(param.trim());
            return minutes > 0 ? minutes : DEFAULT_TIMEOUT_MINUTES;
        } catch (NumberFormatException e) {
            log.warn("paymentTimeoutClose 参数非法, 使用默认 {} 分钟: {}", DEFAULT_TIMEOUT_MINUTES, param);
            return DEFAULT_TIMEOUT_MINUTES;
        }
    }
}
