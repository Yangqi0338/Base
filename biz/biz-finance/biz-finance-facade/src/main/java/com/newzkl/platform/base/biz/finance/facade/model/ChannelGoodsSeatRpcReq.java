package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;

/**
 * 渠道商商品位变动入参
 *
 * <p>渠道商使用样板店样式直接上架商品时, 按实际新增上架条数扣减商品位额度;
 * 商品下架时按同一条数返还商品位额度。扣减与返还共用本入参, 由 Facade 方法区分方向</p>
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
     * 渠道商账号ID
     */
    private PurseEnum.User user;

    /**
     * 变动数量
     * @ext 上架扣减/下架返还的商品位个数, 为空或不大于0时不扣减
     */
    private Integer num;

    /**
     * 关联业务键
     * @ext 扣位场景记样式编码, 上下架联动场景记铺货行主键, 记入变动记录供对账
     */
    private String joinRecordKey;

    /**
     * 按渠道商、数量与关联业务键构造变动入参
     *
     * @param channelId     渠道商账号ID
     * @param num           变动数量
     * @param joinRecordKey 关联业务键
     * @return 渠道商商品位变动入参
     */
    public static ChannelGoodsSeatRpcReq of(PurseEnum.User user, Long channelId, Integer num, String joinRecordKey) {
        ChannelGoodsSeatRpcReq req = new ChannelGoodsSeatRpcReq();
        req.setChannelId(channelId);
        req.setNum(num);
        req.setJoinRecordKey(joinRecordKey);
        req.setUser(user);
        return req;
    }
}
