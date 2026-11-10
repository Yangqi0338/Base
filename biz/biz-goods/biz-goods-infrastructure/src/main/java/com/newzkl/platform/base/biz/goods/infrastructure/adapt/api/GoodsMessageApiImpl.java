package com.newzkl.platform.base.biz.goods.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.goods.domain.adapt.api.EventApi;
import com.newzkl.platform.base.biz.goods.model.goods.event.GoodsSaleStateEvent;
import com.newzkl.platform.base.biz.goods.model.goods.event.SkuEditEvent;
import com.newzkl.platform.base.biz.goods.model.goods.event.SkuStockChangeEvent;
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuAuditEvent;
import com.newzkl.platform.base.biz.goods.model.goods.event.SpuEditEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.facade.GoodsChangeEvent;
import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * {@link EventApi} 的基础设施实现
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

    @Override
    public void publishStockChange(Long skuId, Long spuId, int delta, String orderNo) {
        SkuStockChangeEvent event = new SkuStockChangeEvent(skuId, spuId, delta, orderNo, LocalDateTime.now());
        MQUtil.send(MQ.Tag.STOCK_CHANGE, event);
        log.info("库存变更事件已投递 tag={} skuId={} delta={} orderNo={}",
                MQ.Tag.STOCK_CHANGE, skuId, delta, orderNo);
    }

    /**
     * 投递 SPU 审核完成事件
     *
     * @param tag       事件动作标识
     * @param auditState 审核后状态
     */
    private void sendSpuAudit(String tag, Long spuId, Long accountId, AuditEnum.State auditState) {
        MQUtil.send(tag, new SpuAuditEvent(spuId, accountId, auditState.getCode(), LocalDateTime.now()));
        log.info("商品业务事件已投递 tag={} spuId={} accountId={} auditState={}",
                tag, spuId, accountId, auditState.getCode());
    }

    @Override
    public void publishGoodsChange(GoodsChangeEvent event) {
        if (event == null || event.getSpuId() == null) {
            log.warn("商品变更事件缺少商品主键, 跳过投递: {}", event);
            return;
        }
        MQUtil.send(MQ.Tag.GOODS_CHANGE_EVENT, event);
        log.info("商品变更事件已投递 tag={} spuId={} changeType={} priceUp={} skuCount={}",
                MQ.Tag.GOODS_CHANGE_EVENT, event.getSpuId(), event.getChangeType(), event.getPriceUp(),
                event.getSkuIdList() == null ? 0 : event.getSkuIdList().size());
    }
}
