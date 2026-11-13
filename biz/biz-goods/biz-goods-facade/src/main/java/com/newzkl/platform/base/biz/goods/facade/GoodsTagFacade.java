package com.newzkl.platform.base.biz.goods.facade;

import com.newzkl.platform.base.biz.goods.facade.model.*;
import com.newzkl.platform.base.common.ddd.model.vo.*;
import java.util.List;

/**
 * 商品标签公开契约
 */
public interface GoodsTagFacade {
    /**
     * 批量查询授权商品标签
     * @param query 可信身份与商品范围
     * @return 可见标签
     */
    List<SpuTagsVO> current(GoodsTagsRpcQuery query);
    /**
     * 为可信订单流程采集完整事实
     * @param query 商品范围
     * @return 完整有效标签，不能直接作为 HTTP 响应
     */
    List<SpuTagsVO> capture(GoodsTagCaptureRpcQuery query);
    /**
     * 按当前权限投影历史事实
     * @param query 可信身份与历史快照
     * @return 可见历史标签
     */
    List<SpuTagsVO> historical(GoodsTagHistoryRpcQuery query);
}
