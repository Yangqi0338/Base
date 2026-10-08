package com.newzkl.platform.base.biz.store.model.store.req;

import com.newzkl.platform.base.common.ddd.model.req.BaseReq;
import lombok.Data;

/**
 * 门店保存请求
 *
 * @author fang
 */
@Data
public class StoreReq extends BaseReq {
    /**
     * 门店名称
     */
    private String name;
    /**
     * 门店logo
     */
    private String logo;
    /**
     * 渠道商id
     */
    private Long channelId;
    /**
     * 地址
     */
    private String address;
    /**
     * 门店类型
     */
    private Long type;
    /**
     * 负责人名称
     */
    private String contactName;
    /**
     * 联系方式
     */
    private String contactPhone;
    /**
     * 样式编码
     */
    private String styleCode;
}
