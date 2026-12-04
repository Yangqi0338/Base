package com.newzkl.platform.base.common.core.wechat.req;

/**
 * 微信 get_order_list 请求体（字段名匹配微信 JSON key）
 *
 * @param openid         用户 openid
 * @param pay_time_range 支付时间范围（秒级时间戳）
 * @param order_state    订单状态: 1=待发货, 2=已发货
 * @param page_size      单页条数
 * @param last_index     翻页游标, 首页传 null
 * @author KC
 */
public record WxOrderListReq(
        String openid,
        PayTimeRange pay_time_range,
        Integer order_state,
        Integer page_size,
        String last_index) {

    /**
     * 支付时间范围（秒级时间戳）
     *
     * @param begin_time 开始时间（秒）
     * @param end_time   结束时间（秒）
     */
    public record PayTimeRange(long begin_time, long end_time) {
    }
}
