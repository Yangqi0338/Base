package com.newzkl.platform.base.biz.account.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.account.ChannelEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 渠道商查询入参
 *
 * @author KC
 */
@Data
public class ChannelRpcQuery implements Serializable {

    /**
     * 渠道商ID列表
     */
    private List<Long> idList;

    /**
     * 渠道商名称
     *
     * @ext 模糊匹配
     */
    private String channelName;

    /**
     * 渠道商状态
     */
    private ChannelEnum.State state;


    /**
     * 当前页
     *
     * @ext 分页查询必须显式设置; 缺省(0)会被分页插件翻成 LIMIT 0 而取不到数据
     */
    private Integer pageNo = 0;

    /**
     * 每页条数
     *
     * @ext 受全局单页上限约束(1000), 超过按上限处理
     */
    private Integer pageSize = 0;
}
