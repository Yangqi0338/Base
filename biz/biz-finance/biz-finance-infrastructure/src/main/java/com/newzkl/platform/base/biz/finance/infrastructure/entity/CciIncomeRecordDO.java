package com.newzkl.platform.base.biz.finance.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * CCI 换算记录持久化对象
 *
 * <p>按记录号唯一留痕, 承担换算幂等与审计追溯</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_record_no", type = IndexTypeEnum.UNIQUE, fields = {"recordNo", "delFlag"})
})
public class CciIncomeRecordDO extends BaseDO {

    /**
     * 业务幂等记录号
     */
    @ColumnNotNull
    @ColumnType(length = 64)
    private String recordNo;

    /**
     * 该笔金额
     */
    @ColumnNotNull
    private Money amount;

    /**
     * 旧单价
     * @ext 计算前单价, 8 位小数
     */
    @ColumnNotNull
    @ColumnType(value = MysqlTypeConstant.DECIMAL, length = 24, decimalLength = 8)
    private BigDecimal oldUnitPrice;

    /**
     * 新单价
     * @ext 计算后单价, 8 位小数
     */
    @ColumnNotNull
    @ColumnType(value = MysqlTypeConstant.DECIMAL, length = 24, decimalLength = 8)
    private BigDecimal newUnitPrice;

    /**
     * 换算数量
     * @ext 两位小数向下取整, 按分定点存储
     */
    @ColumnNotNull
    private Money quantity;

    /**
     * 发放时点
     */
    @ColumnNotNull
    private LocalDateTime occurredAt;

    /**
     * 不入池边界标记
     * @ext 历史字段, 当期配置要求 A1/B2 大于 0, 恒为 false
     */
    @ColumnNotNull
    private Boolean zeroApplied;
}
