package com.newzkl.platform.base.biz.order.domain.adapt.api;

import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum.Identity;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import java.util.List;

/**
 * 商品标签出站端口
 */
public interface GoodsTagApi {
    /**
     * 批量读取授权标签
     * @param ids 平台原始商品范围
     * @param identity 当前有效身份
     * @return 商品标签分组
     */
    List<SpuTagsVO> current(List<Long> ids, Identity identity);
    /**
     * 采集完整下单事实
     * @param ids 平台原始商品范围
     * @return 未裁剪的有效标签
     */
    List<SpuTagsVO> capture(List<Long> ids);
    /**
     * 按当前身份查看历史事实
     * @param snapshots 历史事实
     * @param identity 当前有效身份
     * @return 可见标签分组
     */
    List<SpuTagsVO> historical(List<SpuTagsVO> snapshots, Identity identity);
}
