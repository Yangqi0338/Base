package com.newzkl.platform.base.biz.store.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.OldColumnName;

import java.time.LocalDateTime;

/**
 * 门店客户表
 */
@Data
@TableName(autoResultMap = true)
public class StoreAccountDO extends BaseDO {

    /**
     * 门店id
     */
    @Index
    private Long storeId;
    /**
     * 客户id
     */
    @Index
    private Long accountId;

    /**
     * 渠道商ID
     */
    @Index
    private Long channelId;

    /**
     * 最后进店时间
     */
    private LocalDateTime lastViewTime;

    /**
     * 最后支付时间
     */
    private LocalDateTime lastPayTime;

    /**
     * 最后支付金额
     */
    private Money lastPayAmount;

    /**
     * 拉黑状态: 已拉黑 / 未拉黑, 落库 0/1, 见 {@link CommonEnum.YesOrNo}
     */
    private CommonEnum.YesOrNo relationType;

    /**
     * 是否默认：1 是
     *
     * @ext 字段正名 isDefault, 存量列名仍为 defult
     */
    @OldColumnName("defult")
    private CommonEnum.YesOrNo isDefault;

}