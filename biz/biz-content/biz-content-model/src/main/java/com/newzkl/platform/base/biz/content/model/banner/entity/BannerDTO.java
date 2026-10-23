package com.newzkl.platform.base.biz.content.model.banner.entity;

import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerJumpType;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.dto.BaseDTO;
import lombok.Data;

/**
 * 轮播图领域实体
 *
 * @author KC
 */
@Data
public class BannerDTO extends BaseDTO {

    /**
     * 业务类型
     */
    private BannerBizType bizType;

    /**
     * 轮播图地址
     */
    private String imageUrl;

    /**
     * 跳转类型
     */
    private BannerJumpType jumpType;

    /**
     * 跳转目标ID
     * @ext 现仅存讲师/课程主键, 由前端拼接详情接口
     */
    private Long jumpId;

    /**
     * 排序值
     * @ext 升序, 值越小越靠前
     */
    private Integer sort;

    /**
     * 是否启用
     */
    private CommonEnum.YesOrNo isEnabled;
}
