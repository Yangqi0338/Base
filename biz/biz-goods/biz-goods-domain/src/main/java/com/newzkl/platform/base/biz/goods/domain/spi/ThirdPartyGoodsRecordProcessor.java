package com.newzkl.platform.base.biz.goods.domain.spi;

import cn.hutool.extra.spring.SpringUtil;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.ddd.model.constant.SpuErrorCode;
import com.newzkl.platform.base.biz.goods.domain.service.ThirdPartyGoodsDomain;
import com.newzkl.platform.base.common.ddd.domain.Processor;
import com.newzkl.platform.base.common.ddd.facade.ThirdPartyGoodsResult;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 第三方商品同步派发器 按平台类型路由到匹配策略
 *
 * <p>镜像 biz-order {@code ThirdPartyOrderProcessor} 的 ObjectProvider 派发 + 统一记录范式
 * 派发器本身不参与策略匹配。</p>
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ThirdPartyGoodsRecordProcessor extends Processor {

    /**
     * 商品同步动作名 落 ThirdPartyGoodsRecordDO.interfaceName
     */
    private static final String INTERFACE_GOODS_EVENT = "goodsEvent";

    private final ObjectProvider<ThirdPartyGoodsStrategy> strategyProvider;

    private final ThirdPartyGoodsDomain thirdPartyGoodsDomain;

    /**
     * 获取第三方商品同步派发器
     *
     * <p>供入口侧按平台类型派发同步动作</p>
     *
     * @return 派发器实例
     */
    public static ThirdPartyGoodsRecordProcessor find() {
        return SpringUtil.getBean(ThirdPartyGoodsRecordProcessor.class);
    }

    /**
     * 同步第三方商品(派发器) 按平台类型路由到匹配策略 成功/失败均落追加式记录
     *
     * @param platformType 平台类型
     * @param outSpuId     外部商品ID
     * @param itemJson     第三方推送的商品数据 JSON
     * @return 同步结果，来源缺失或无法唯一匹配时抛出异常
     */
    public ThirdPartyGoodsResult sync(ThirdPartyOrderEnum.PlatformTypeEnum platformType, String outSpuId, String itemJson) {
        ThrowsException.isTrue(platformType == null, SpuErrorCode.THIRD_PARTY_REFRESH_UNAVAILABLE);
        try {
            ThirdPartyGoodsStrategy strategy = requireStrategy(platformType);
            ThirdPartyGoodsResult result = strategy.sync(platformType, outSpuId, itemJson);
            storeRecord(platformType, outSpuId, result, CommonEnum.RequestStatusEnum.SUCCESS, null);
            log.info("三方商品同步完成 platformType={} outSpuId={}", platformType, outSpuId);
            return result;
        } catch (RuntimeException e) {
            storeRecord(platformType, outSpuId, null, CommonEnum.RequestStatusEnum.FAILED, e.getMessage());
            log.error("三方商品同步失败 platformType={} outSpuId={}", platformType, outSpuId, e);
            throw e;
        }
    }

    /**
     * 明确指定来源时只允许唯一匹配。历史商品缺少来源时仅允许单策略部署。
     */
    public ThirdPartyGoodsStrategy requireStrategy(ThirdPartyOrderEnum.PlatformTypeEnum platformType) {
        ThirdPartyGoodsStrategy strategy = matchStrategy(platformType);
        ThrowsException.isTrue(strategy == null, SpuErrorCode.THIRD_PARTY_REFRESH_UNAVAILABLE);
        return strategy;
    }

    private ThirdPartyGoodsStrategy matchStrategy(ThirdPartyOrderEnum.PlatformTypeEnum platformType) {
        List<ThirdPartyGoodsStrategy> matches = strategyProvider.stream()
                .filter(strategy -> platformType == null || strategy.supports(platformType))
                .limit(2)
                .toList();
        ThrowsException.isTrue(matches.size() > 1, SpuErrorCode.THIRD_PARTY_REFRESH_UNAVAILABLE);
        return matches.isEmpty() ? null : matches.getFirst();
    }

    /**
     * 统一存储一次同步动作 从 ThirdPartyGoodsResult 取已序列化 req/res 落追加式动作日志
     *
     * <p>存储失败仅记日志不抛出 不影响三方商品同步主流程</p>
     */
    private void storeRecord(ThirdPartyOrderEnum.PlatformTypeEnum platformType, String outSpuId,
                             ThirdPartyGoodsResult result, CommonEnum.RequestStatusEnum status, String errorMessage) {
        try {
            String requestJson = result == null ? null : result.getGoodsReq();
            String responseJson = result == null ? null : result.getGoodsRes();
            String recordOutSpuId = result == null || result.getOutSpuId() == null ? outSpuId : result.getOutSpuId();
            thirdPartyGoodsDomain.recordAction(platformType, recordOutSpuId, INTERFACE_GOODS_EVENT,
                    requestJson, responseJson, status, errorMessage);
        } catch (Exception ex) {
            log.error("存储三方商品同步记录失败 platformType={} outSpuId={}", platformType, outSpuId, ex);
        }
    }
}
