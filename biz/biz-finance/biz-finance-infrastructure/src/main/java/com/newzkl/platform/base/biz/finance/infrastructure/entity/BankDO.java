package com.newzkl.platform.base.biz.finance.infrastructure.entity;


import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseIdDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.ColumnNotNull;
import org.dromara.autotable.annotation.ColumnType;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.mysql.MysqlTypeConstant;

/**
 * 银行 #purse
 *
 * @author kc
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
public class BankDO extends BaseIdDO {

    /**
     * 银行编码
     */
    @Index
    private String bankCode;

    /**
     * 银行名称
     */
    private String bankName;

    /**
     * 停用启用状态
     * @ext 1 启用, 0 停用; 老数据默认启用
     */
    @ColumnNotNull(true)
    @ColumnDefault("1")
    @ColumnType(value = MysqlTypeConstant.TINYINT)
    private CommonEnum.YesOrNo status;

}