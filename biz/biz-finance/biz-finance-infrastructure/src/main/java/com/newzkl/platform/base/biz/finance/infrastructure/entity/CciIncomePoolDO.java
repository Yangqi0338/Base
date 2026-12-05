package com.newzkl.platform.base.biz.finance.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

import java.math.BigDecimal;

/**
 * CCI 资金池持久化对象
 *
 * <p>全局单行: 总资金与虚拟资金随换算原子回写, 高精度小数避免价格漂移</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class CciIncomePoolDO extends BaseDO {

    /**
     * 总资金 S
     * @ext 高精度小数, 初始 0
     */
    @ColumnNotNull
    @ColumnType(value = MysqlTypeConstant.DECIMAL, length = 24, decimalLength = 8)
    private BigDecimal totalCapital;

    /**
     * 虚拟资金 V
     * @ext 高精度小数, 初始 0
     */
    @ColumnNotNull
    @ColumnType(value = MysqlTypeConstant.DECIMAL, length = 24, decimalLength = 8)
    private BigDecimal virtualCapital;
}
