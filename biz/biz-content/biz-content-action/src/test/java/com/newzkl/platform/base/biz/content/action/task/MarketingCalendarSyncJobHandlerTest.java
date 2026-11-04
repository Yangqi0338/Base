package com.newzkl.platform.base.biz.content.action.task;

import com.newzkl.platform.base.biz.content.domain.service.MarketingCalendarDomain;
import com.newzkl.platform.base.common.core.model.exception.BaseErrorCode;
import com.newzkl.platform.base.common.core.model.exception.BusinessException;
import com.newzkl.platform.base.common.core.utils.common.FeiShuMessageSendUtil;
import com.xxl.job.core.biz.model.ReturnT;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mockStatic;

/**
 * 营销日历同步任务回归
 *
 * @author KC
 */
@ExtendWith(MockitoExtension.class)
class MarketingCalendarSyncJobHandlerTest {

    /**
     * 营销日历领域服务
     */
    @Mock
    private MarketingCalendarDomain marketingCalendarDomain;

    /**
     * 被测任务
     */
    @InjectMocks
    private MarketingCalendarSyncJobHandler jobHandler;

    @Test
    void returnsSuccessWhenSyncPasses() {
        ReturnT<String> result = jobHandler.sync(null);

        assertThat(result.getCode()).isEqualTo(ReturnT.SUCCESS_CODE);
    }

    @Test
    void alertsFeishuWhenSyncFails() {
        doThrow(new BusinessException(BaseErrorCode.BUSY, "短信验证码无效"))
                .when(marketingCalendarDomain).sync();

        try (MockedStatic<FeiShuMessageSendUtil> mocked = mockStatic(FeiShuMessageSendUtil.class)) {
            ReturnT<String> result = jobHandler.sync(null);

            assertThat(result.getCode()).isEqualTo(ReturnT.FAIL_CODE);
            mocked.verify(() -> FeiShuMessageSendUtil.sendTextMessage(contains("营销日历同步失败")));
        }
    }
}
