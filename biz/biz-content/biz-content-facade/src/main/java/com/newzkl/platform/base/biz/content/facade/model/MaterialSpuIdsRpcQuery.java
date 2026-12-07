package com.newzkl.platform.base.biz.content.facade.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * SPU 短视频关系统计批量查询入参
 *
 * @author KC
 */
@Data
public class MaterialSpuIdsRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /** SPU 主键列表 */
    private List<Long> spuIdList;
}
