package com.newzkl.platform.base.biz.finance.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 全量动账记录分页查询
 */
@Data
public class AccountAlterRecordRpcQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 钱包科目
     */
    private PurseEnum.Type purseType;

    /**
     * 关联业务键
     */
    private String joinRecordKey;

    /**
     * 变动类型列表
     */
    private List<PurseEnum.AlterType> alterTypeList;

    /**
     * 进出方向
     */
    private EarningsEnum.PurseAlterTypeEnum earningAlterType;

    /**
     * 创建开始时间
     */
    private LocalDateTime createStartTime;

    /**
     * 创建结束时间
     */
    private LocalDateTime createEndTime;

    /**
     * 当前页
     */
    private Integer pageNo;

    /**
     * 每页数量
     */
    private Integer pageSize;
}
