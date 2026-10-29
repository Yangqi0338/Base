package com.newzkl.platform.base.biz.goods.infrastructure.support;

import lombok.Data;

/**
 * 基础数据实体类
 *
 * @author god
 */
@Data
public abstract class CategoryLayerDO extends CategoryBaseDO {
    /**
     * 父ID
     */
    protected Long pid;
    /**
     * 祖先链, 含虚拟根 0, 不含自身, 逗号分隔逗号结尾
     * @ext 根节点为 "0,"；子节点为 "父pidList+父id+,"；用于树路径查询
     */
    protected String pidList;
    /**
     * 层级深度，根节点为1
     */
    protected Integer level;
}
