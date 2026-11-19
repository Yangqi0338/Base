package com.newzkl.platform.base.biz.content.model.res;

import com.newzkl.platform.base.common.ddd.model.dto.BaseInfo;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 项目视频视图对象
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class MaterialVideoInfo extends BaseInfo {

    /**
     * 名称
     */
    private String name;

    /**
     * 视频地址
     */
    private String url;

    /**
     * 顺序 (升序, 从 0 开始)
     */
    private Integer index;
}
