package com.newzkl.platform.base.biz.goods.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.NumberCommaListTypeHandler;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.Index;

import java.util.List;

/**
* 品牌
* @author fang
*/
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class BrandDO extends BaseDO {
    /** 来自上游平台的只读副本，避免覆盖历史本地同 ID 数据。 */
    private Boolean platformMirror;

	/**
	 * 用户ID
	 */
    @Index
	private Long accountId;
	/**
	 * 名称
	 * @ext 查询
	 */
	private String name;
	/**
	 * 图标
	 */
	private String logo;
    /**
     * 已绑定的分类 ID 集合
     *
     * <p>存库为逗号拼接字符串 (category_id_list), 由 NumberCommaListTypeHandler
     * 自动完成 List 与串的互转; 分类绑定品牌的唯一真源, 分类侧不再冗余存储</p>
     */
    @Index
    @TableField(value = "category_id_list", typeHandler = NumberCommaListTypeHandler.class)
    private List<Long> categoryIdList;
}