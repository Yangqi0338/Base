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
 *
 * <p>对齐 biz-goods {@code GoodsMessageApiImpl}: 经 {@code MQUtil} 把账户业务事件投到对应 tag,
 * 负载为事件本体不带包装字段。{@code occurredAt} 在本 impl 打戳 —— 与业务写同事务, 重试时已随负载落库不漂移。</p>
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