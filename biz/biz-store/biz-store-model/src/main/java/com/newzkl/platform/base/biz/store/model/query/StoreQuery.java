package com.newzkl.platform.base.biz.store.model.query;

import cn.hutool.core.collection.CollUtil;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;

import java.util.List;

/**
 * 门店查询
 *
 * @author fang
 */
@Data
public class StoreQuery extends BizPageQuery {
    /**
     * 渠道商ID列表
     */
    private List<Long> channelIdList;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 门店名称
     */
    private String name;

    /**
     * 门店类型
     */
    private Long categoryId;

    /**
     * 获取渠道商ID
     *
     * @return 渠道商ID，未设置返回 null
     */
    public Long getChannelId() {
        return CollUtil.getFirst(channelIdList);
    }

    /**
     * 设置渠道商ID
     *
     * @param channelId 渠道商ID
     */
    public void setChannelId(Long channelId) {
        this.channelIdList = doWrapperList(channelIdList, channelId);
    }
}
