package com.newzkl.platform.base.biz.content.model.banner.res;

import com.newzkl.platform.base.biz.content.model.banner.enums.BannerBizType;
import com.newzkl.platform.base.biz.content.model.banner.enums.BannerJumpType;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 轮播图出参
 *
 * <p>{@code id} / {@code createTime} 由 {@code BaseRes} 提供。</p>
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class BannerRes extends BaseRes implements Serializable {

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
