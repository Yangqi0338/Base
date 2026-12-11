package com.newzkl.platform.base.biz.content.model.res;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 素材库容量
 *
 * @author KC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialCapacityRes {

    /**
     * 已用条数
     * @ext 仅统计普通素材, 业务素材不占容量
     */
    private Integer used;

    /**
     * 容量上限
     */
    private Integer max;
}
