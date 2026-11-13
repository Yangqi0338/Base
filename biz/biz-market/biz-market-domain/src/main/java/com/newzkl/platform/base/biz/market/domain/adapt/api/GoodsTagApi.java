package com.newzkl.platform.base.biz.market.domain.adapt.api;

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
}
