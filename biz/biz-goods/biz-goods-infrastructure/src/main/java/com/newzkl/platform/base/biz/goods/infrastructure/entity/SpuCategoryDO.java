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


}