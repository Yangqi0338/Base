package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.model.goods.event.GoodsSaleStateEvent;
import com.newzkl.platform.base.biz.goods.model.goods.event.SkuEditEvent;
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuAuditEvent;
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuEditEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * {@link EventApi} 的基础设施实现
 *
 * <p>对齐 biz-order {@code LocalMessageApiImpl}: 经 {@code MQUtil} 把商品业务事件投到各自 tag。
 * 一个事件一个 tag 负载即事件本体不带包装字段, 订阅方按 tag 区分事件类型。
 * 拆服务时只改本 impl 为远程发送, 领域层零改动</p>
 *
 * <p>负载的 {@code occurredAt} 统一在本 impl 打戳: 本类即生产方, 且 {@code MQUtil.send}
 * 与业务写同事务, 此刻的 {@code now()} 即业务发生时间; 消息重试时时间已随负载落库不会漂移</p>
 *
 * @author KC
 */
@Slf4j
@Component("goodsMessageApi")
public class GoodsMessageApiImpl implements EventApi {

    @Override
    public void publishSpuEdit(Long spuId) {
        MQUtil.send(MQ.Tag.GOODS_SPU_EDIT_EVENT, new SpuEditEvent(spuId));
        log.info("商品业务事件已投递 tag={} spuId={}", MQ.Tag.GOODS_SPU_EDIT_EVENT, spuId);
    }

    @Override
    public void publishSkuEdit(Long spuId, List<Long> skuIdList) {
        MQUtil.send(MQ.Tag.GOODS_SKU_EDIT_EVENT,
                new SkuEditEvent(spuId, null, skuIdList, LocalDateTime.now()));
        log.info("商品业务事件已投递 tag={} spuId={} skuIdList={}",
                MQ.Tag.GOODS_SKU_EDIT_EVENT, spuId, skuIdList);
    }

    @Override
    public void publishSkuAdd(Long spuId, Long accountId, List<Long> skuIdList) {
        MQUtil.send(MQ.Tag.GOODS_SKU_ADD_EVENT,
                new SkuEditEvent(spuId, accountId, skuIdList, LocalDateTime.now()));
        log.info("商品业务事件已投递 tag={} spuId={} accountId={} skuIdList={}",
                MQ.Tag.GOODS_SKU_ADD_EVENT, spuId, accountId, skuIdList);
    }

    @Override
    public void publishSkuDelete(Long spuId, Long accountId, List<Long> skuIdList) {
        MQUtil.send(MQ.Tag.GOODS_SKU_DELETE_EVENT,
                new SkuEditEvent(spuId, accountId, skuIdList, LocalDateTime.now()));
        log.info("商品业务事件已投递 tag={} spuId={} accountId={} skuIdList={}",
                MQ.Tag.GOODS_SKU_DELETE_EVENT, spuId, accountId, skuIdList);
    }

    @Override
    public void publishSaleState(List<Long> spuIdList, Integer sourceState, Integer newState) {
        if (spuIdList == null || spuIdList.isEmpty()) {
            return;
        }
        // 逐 SPU 投递: 订阅方按单个 spuId 反查收件人, 一条消息只能带自己那一个 spuId
        for (Long spuId : spuIdList) {
            MQUtil.send(MQ.Tag.GOODS_SPU_STATE_EVENT,
                    new GoodsSaleStateEvent(Collections.singletonList(spuId), sourceState, newState,
                            LocalDateTime.now()));
            log.info("商品业务事件已投递 tag={} spuId={} sourceState={} newState={}",
                    MQ.Tag.GOODS_SPU_STATE_EVENT, spuId, sourceState, newState);
        }
    }

    @Override
    public void publishSkuPrice(Long spuId, List<Long> skuIdList) {
        MQUtil.send(MQ.Tag.GOODS_SKU_PRICE_EVENT,
                new SkuEditEvent(spuId, null, skuIdList, LocalDateTime.now()));
        log.info("商品业务事件已投递 tag={} spuId={} skuIdList={}",
                MQ.Tag.GOODS_SKU_PRICE_EVENT, spuId, skuIdList);
    }

    @Override
    public void publishSpuAuditSubmit(Long spuId, Long accountId) {
        sendSpuAudit(MQ.Tag.GOODS_SPU_AUDIT_SUBMIT, spuId, accountId, AuditEnum.State.AUDITING);
    }

    @Override
    public void publishSpuAuditPass(Long spuId, Long accountId) {
        sendSpuAudit(MQ.Tag.GOODS_SPU_AUDIT_PASS, spuId, accountId, AuditEnum.State.SUCCESS);
    }

    @Override
    public void publishSpuAuditRefuse(Long spuId, Long accountId) {
        sendSpuAudit(MQ.Tag.GOODS_SPU_AUDIT_REFUSE, spuId, accountId, AuditEnum.State.FAIL);
    }

    @Override
    public void publishSpuAuditStop(Long spuId, Long accountId) {
        sendSpuAudit(MQ.Tag.GOODS_SPU_AUDIT_STOP, spuId, accountId, AuditEnum.State.STOP);
    }

    /**
     * 投递 SPU 审核事件(四个动作同负载, 动作由 tag 区分)
     *
     * @param tag       审核动作 tag
     * @param auditState 审核后状态, 落到负载供订阅方判读
     */
    private void sendSpuAudit(String tag, Long spuId, Long accountId, AuditEnum.State auditState) {
        MQUtil.send(tag, new SpuAuditEvent(spuId, accountId, auditState.getCode(), LocalDateTime.now()));
        log.info("商品业务事件已投递 tag={} spuId={} accountId={} auditState={}",
                tag, spuId, accountId, auditState.getCode());
    }
}
