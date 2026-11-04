package com.newzkl.platform.base.biz.content.action.task;

import cn.hutool.core.util.StrUtil;
import com.newzkl.platform.base.biz.content.domain.service.MarketingCalendarDomain;
import com.newzkl.platform.base.common.core.utils.common.FeiShuMessageSendUtil;
import com.xxl.job.core.biz.model.ReturnT;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 营销日历每日同步任务
 *
 * <p>调度周期在 xxl-job 后台配置; 失败或登录态过期时发飞书告警</p>
 *
 * @author KC
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MarketingCalendarSyncJobHandler {

    /**
     * 任务成功返回码
     */
    private static final String SUCCESS = "SUCCESS";

    /**
     * 告警消息最大长度
     */
    private static final int MAX_ALERT_LENGTH = 500;

    private final MarketingCalendarDomain marketingCalendarDomain;

    /**
     * 同步营销日历
     *
     * @param param job 参数, 未使用
     * @return 执行结果
     */
    @XxlJob("marketingCalendarSync")
    public ReturnT<String> sync(String param) {
        try {
            marketingCalendarDomain.sync();
            return new ReturnT<>(SUCCESS);
        } catch (Exception e) {
            log.error("营销日历同步失败", e);
            String message = StrUtil.maxLength(
                    StrUtil.blankToDefault(e.getMessage(), "未知异常"), MAX_ALERT_LENGTH);
            sendAlert(message);
            return new ReturnT<>(ReturnT.FAIL_CODE, "营销日历同步失败: " + message);
        }
    }

    /**
     * 发送飞书告警
     *
     * @param message 告警内容
     */
    private void sendAlert(String message) {
        try {
            FeiShuMessageSendUtil.sendTextMessage("营销日历同步失败: " + message);
        } catch (Exception e) {
            log.error("营销日历同步告警发送失败", e);
        }
    }
}
