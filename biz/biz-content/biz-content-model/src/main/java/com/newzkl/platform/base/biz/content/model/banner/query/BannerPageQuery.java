package com.newzkl.platform.base.biz.content.model.banner.query;

import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 轮播图分页查询入参
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class BannerPageQuery extends PageQuery implements Serializable {

    /**
     * 业务类型
     */
    private BannerBizType bizType;

    /**
     * 是否启用
     */
    private CommonEnum.YesOrNo isEnabled;
}
