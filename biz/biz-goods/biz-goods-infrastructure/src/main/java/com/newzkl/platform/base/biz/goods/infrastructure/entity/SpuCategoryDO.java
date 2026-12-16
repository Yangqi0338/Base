package com.newzkl.platform.base.biz.goods.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.goods.infrastructure.support.CategoryLayerDO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品分类
 *
 * @author fang
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class SpuCategoryDO extends CategoryLayerDO {
    /** 来自上游平台的只读副本，避免覆盖历史本地同 ID 数据。 */
    private Boolean platformMirror;



}