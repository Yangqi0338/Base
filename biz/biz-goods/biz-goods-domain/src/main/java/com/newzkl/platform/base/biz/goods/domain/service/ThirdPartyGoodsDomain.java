package com.newzkl.platform.base.biz.goods.domain.service;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.goods.PalletGoodsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.order.ThirdPartyOrderEnum;

/**
 * 第三方商品同步领域服务
 *
 * <p>维护同步动作记录与外部商品状态回写</p>
 *
 * @author KC
 */
public interface ThirdPartyGoodsDomain {

    /**
     * 记录一次三方商品同步动作 追加式动作日志 每次调用落一行 不做去重
     *
     * <p>requestJson/responseJson 为调用方已序列化的 JSON 文本 直接落库不再二次序列化</p>
     *
     * @param platformType  平台类型
     * @param outSpuId      外部商品ID
     * @param interfaceName 接口/动作名 如 goodsEvent
     * @param requestJson   请求 JSON 文本
     * @param responseJson  响应 JSON 文本 可空
     * @param requestStatus 请求状态
     * @param errorMessage  错误信息 可空
     */
    void recordAction(ThirdPartyOrderEnum.PlatformTypeEnum platformType, String outSpuId, String interfaceName,
                      String requestJson, String responseJson, CommonEnum.RequestStatusEnum requestStatus, String errorMessage);

    /**
     * 第三方商品状态同步回写 按 outSpuId 反查本系统 SPU (channelType=OUT), 命中则回写
     * {@code outState} 并将 {@code state} 置为 平台下架 (PLATFORM_DOWN), 同时联动该 SPU
     * 全部渠道商铺货行下架禁售
     *
     * <p>任一三方商品事件均将平台 SPU
     * 置平台下架 (待平台侧重新上架), 三方自身上下架态只落 {@code out_state}。
     * 渠道铺货联动复用 {@code DistributionApi#down}, 仅覆盖已上架/已下架两态。
     * 幂等: 覆盖写, 同值重复推送无额外副作用; 不发布上下架事件。
     * 名称/价格/库存等
     * 全量重同步不在本方法范围 (NEEDS-HUMAN-DECISION)</p>
     *
     * @param outSpuId 外部商品(SPU)ID
     * @param outState 外部商品状态 0 已上架 1 已下架 (同 {@code spu.out_state} 语义)
     * @return 命中的 SPU 主键; 查无返回 null (调用方据此落失败原因, 不抛栈)
     */
    Long syncSpuOutState(String outSpuId, PalletGoodsEnum.OutState outState, ThirdPartyOrderEnum.PlatformTypeEnum platformType);
}
