package com.newzkl.platform.base.biz.store.model.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.store.StoreZoneEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

import java.util.List;

/**
 * 门店专区领域对象
 *
 * @author KC
 */
@Data
public class StoreZoneQuery extends PageQuery {

    /**
     * 查询内容
     * @ext 匹配门店专区名称/ID
     */
    private String searchContent;

    /**
     * 状态: 启用 / 禁用, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo state;

    /**
     * 数据类型
     * @ext 0=专区本地数据, 1=商品快照
     */
    private StoreZoneEnum.Type dataType;

    /**
     * 上级专区id
     */
    private Long pid;

    /**
     * 上级专区id集合
     */
    private List<Long> pidList;

    /**
     * 专区code
     */
    private String zoneCode;

    /**
     * 专区code集合
     */
    private List<String> zoneCodeList;
}
