package com.newzkl.platform.base.biz.goods.model.goods.entity;

import com.newzkl.platform.base.common.ddd.model.enums.audit.AuditEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;

import java.util.List;

/**
 * 品牌
 * @author fang
 */
@Data
public class BrandDTO extends BaseRes {

     /**
     * 添加人
     */
     private Long accountId;
     /**
     * 名称
     */
     private String name;
     /**
     * LOGO
     */
     private String logo;
    /**
     * 已绑定的分类 ID 集合
     *
     * <p>出参为数组, 元素按全局 Long→String 序列化为字符串</p>
     */
    private List<Long> categoryIdList;
}