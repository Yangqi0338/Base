package com.newzkl.platform.base.biz.content.model.query;

import com.newzkl.platform.base.common.ddd.model.enums.content.MarketingEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 营销日历查询条件
 *
 * @author KC
 */
@Data
public class MarketingCalendarQuery implements Serializable {

    /**
     * 节点类型筛选
     * @ext 非空时覆盖当前账号关注集合
     */
    private List<MarketingEnum.FestivalType> festivalTypes;

    /**
     * 节点标题
     * @ext 模糊匹配
     */
    private String title;
}
