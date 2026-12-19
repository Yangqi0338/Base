package com.newzkl.platform.base.biz.store.application.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.newzkl.platform.base.biz.store.model.query.StoreQuery;
import com.newzkl.platform.base.biz.store.model.req.StoreOrderPayReq;
import com.newzkl.platform.base.biz.store.model.req.StoreOrderPayRes;
import com.newzkl.platform.base.biz.store.model.res.StoreRes;

/**
 * 门店应用服务
 *
 * @author KC
 */
public interface StoreService {

    /**
     * 查询门店
     */
    StoreRes store(Long storeId);

    /**
     * 分页查询门店列表
     *
     * <p>支持手机号解析账号后筛选门店，并对当前页门店批量补充账号资料、会员数、在售商品数与自营标识</p>
     *
     * @param query 门店查询条件
     * @return 门店分页
     */
    Page<StoreRes> storePage(StoreQuery query);

    /**
     * 按渠道商查门店 (证书申请等链账户场景取开通信息快照)
     *
     * @param channelId 渠道商账号ID
     * @return 门店信息, 渠道商未开通门店返回 null
     */
    StoreRes storeByChannel(Long channelId);

    /**
     * 数智门店购买下单支付
     *
     * <p>校验下单账号身份 (渠道商或会员),
     * 渠道商已开通门店时拒绝, 随后经资金域出站端口下单支付。</p>
     *
     * @param orderPay 门店订单支付入参

     * @return 支付结果
     */
    StoreOrderPayRes orderPay(StoreOrderPayReq orderPay);
}
