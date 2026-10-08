package com.newzkl.platform.base.biz.store.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.newzkl.platform.base.biz.store.model.store.entity.StoreExtInfo;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.OldColumnName;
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
     * 额外信息
     */
    @JsonSerializable
    private StoreExtInfo extInfo;
}