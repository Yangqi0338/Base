package com.newzkl.platform.base.common.ddd.model.tag;

import com.newzkl.platform.base.common.ddd.model.enums.goods.SpuEnum;
import lombok.Builder;

import java.math.BigDecimal;

/**
 * 商品标签判断上下文
 *
 * <p>只承载调用方已取得的原始事实, 字段为空表示未知, 对应规则按不命中处理;
 * 新增标签时在此扩展事实字段, 规则解析入口签名不变</p>
 *
 * @param deliverTimeType 发货时效类型
 * @param uploadVideoFlag 是否上传短视频 1 是 0 否
 * @param freePost 运费模板是否包邮
 * @param chainEvidence 是否已上链存证
 * @param refundRate 售后率
 * @param stableSupply 供货是否稳定
 * @author KC
 */
@Builder
public record GoodsTagContext(
        SpuEnum.DeliverTimeType deliverTimeType,
        Integer uploadVideoFlag,
        Boolean freePost,
        Boolean chainEvidence,
        BigDecimal refundRate,
        Boolean stableSupply) {
}
