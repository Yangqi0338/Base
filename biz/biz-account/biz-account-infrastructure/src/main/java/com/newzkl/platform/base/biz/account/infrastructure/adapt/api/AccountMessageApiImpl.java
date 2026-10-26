package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.AccountEventApi;
import com.newzkl.platform.base.biz.account.model.event.AccountRegisteredEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * {@link AccountEventApi} 的基础设施实现
 */
@Slf4j
@Component("accountMessageApi")
public class AccountMessageApiImpl implements AccountEventApi {

    @Override
    public void publishAccountRegistered(Long accountId, AccountEnum.Identity identity) {
        MQUtil.send(MQ.Tag.ACCOUNT_REGISTERED, new AccountRegisteredEvent(accountId, identity, LocalDateTime.now()));
        log.info("账户业务事件已投递 tag={} accountId={} identity={}", MQ.Tag.ACCOUNT_REGISTERED, accountId, identity);
    }
}