package com.newzkl.platform.base.biz.store.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.biz.store.model.dto.StoreExtInfo;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import org.dromara.autotable.annotation.Index;
import org.dromara.mpe.autofill.annotation.JsonSerializable;

/**
* 门店
* @author fang
*/
@Data
@TableName(autoResultMap = true)
public class StoreDO extends BaseDO {
	/**
	 * 门店名称
	 */
    @Index
	private String name;
	/**
	 * 门店logo
	 */
	private String logo;
	/**
	 * 地址
	 */
	private String address;
	/**
	 * 渠道商ID
	 */
    @Index
	private Long channelId;

    /**
     * 样式code
     */
    @Index
    private String styleCode;

    /**
     * 门店类型
     */
//    @OldColumnName("type")
    private Long categoryId;

    /**
     * BI 累计总销量, 不随上下架/取消选品回减
     *
     * <p>只允许 {@code StoreRepositoryImpl#updateTotalSellNum} 的单调更新写入,
     * 禁止 {@code storeSave}/{@code storeEdit} 等通用更新用旧 DTO 覆盖该列。</p>
     */
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Long totalSellNum;

    /**
     * 额外信息
     */
    @JsonSerializable
    private StoreExtInfo extInfo;
}