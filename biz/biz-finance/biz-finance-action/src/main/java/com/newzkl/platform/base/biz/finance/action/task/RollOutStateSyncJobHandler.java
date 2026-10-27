package com.newzkl.platform.base.biz.finance.action.task;

import com.newzkl.platform.base.biz.finance.application.purse.service.WithdrawService;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 转出进度同步 job
 *
 * <p>回调可能丢失 (notify 地址未配、网络异常、验签失败), 由查询兜底: 扫已审核通过但三方未到账的
 * 转出申请, 逐笔调汇付余额支付查询, 成功的回写「已到账 + 汇付全局流水号」。</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RollOutStateSyncJobHandler {

    /**
     * job 成功返回码
     */
    private static final String SUCCESS = "SUCCESS";

    private final WithdrawService withdrawService;

    /**
     * 同步三方未到账的转出申请
     *
     * @param param job 参数 (未使用)
     * @return 执行结果
     */
    @XxlJob("rollOutStateSync")
    public ReturnT<String> rollOutStateSync(String param) {
        int synced = withdrawService.syncRollOutStates();
        log.info("转出进度同步完成, 本轮回写 {} 笔", synced);
        return new ReturnT<>(SUCCESS);
    }
}
