package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.AccountEventApi;
import com.newzkl.platform.base.biz.account.model.event.AccountRegisteredEvent;
import com.newzkl.platform.base.biz.account.model.event.MemberDatasetEvent;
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

    @Override
    public void publishMemberDatasetRegister(Long memberId, LocalDateTime occurredAt) {
        // eventId 按会员id确定 (注册一次幂等), 负载仅带标识与时间, 快照由消费端回查会员档案组装
        String eventId = "member-reg-" + memberId;
        MQUtil.send(MQ.Tag.MEMBER_DATASET_REGISTER, new MemberDatasetEvent(eventId, memberId, occurredAt));
        log.info("会员数据集注册存证事件已投递 tag={} memberId={}", MQ.Tag.MEMBER_DATASET_REGISTER, memberId);
    }

    @Override
    public void publishMemberDatasetUpdate(Long memberId, LocalDateTime occurredAt) {
        // eventId 按会员id+毫秒时间戳生成 (每次更新独立), 同一消息重发负载一致天然幂等
        String eventId = "member-upd-" + memberId + "-" + occurredAt.toLocalTime().toNanoOfDay();
        MQUtil.send(MQ.Tag.MEMBER_DATASET_UPDATE, new MemberDatasetEvent(eventId, memberId, occurredAt));
        log.info("会员数据集更新存证事件已投递 tag={} memberId={}", MQ.Tag.MEMBER_DATASET_UPDATE, memberId);
    }
}