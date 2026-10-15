package com.newzkl.platform.base.biz.finance.facade.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商商品位扣减入参
 *
 * <p>渠道商使用样板店样式直接上架商品时, 按实际新增上架条数扣减商品位额度</p>
 *
 * @author KC
 */
@Data
public class ChannelGoodsSeatRpcReq implements Serializable {

    /**
     * 渠道商账号ID
     */
    private Long channelId;

    /**
     * 扣减数量
     * @ext 实际新增上架商品条数, 为空或不大于0时不扣减
     */
    private Integer num;

    /**
     * 关联业务键
     * @ext 样式编码, 记入变动记录
     */
    private String joinRecordKey;

    /**
     * 按渠道商、数量与关联业务键构造扣减入参
     *
     * @param channelId     渠道商账号ID
     * @param num           扣减数量
     * @param joinRecordKey 关联业务键
     * @return 渠道商商品位扣减入参
     */
    public static ChannelGoodsSeatRpcReq of(Long channelId, Integer num, String joinRecordKey) {
        ChannelGoodsSeatRpcReq req = new ChannelGoodsSeatRpcReq();
        req.setChannelId(channelId);
        req.setNum(num);
        req.setJoinRecordKey(joinRecordKey);
        return req;
    }
}
