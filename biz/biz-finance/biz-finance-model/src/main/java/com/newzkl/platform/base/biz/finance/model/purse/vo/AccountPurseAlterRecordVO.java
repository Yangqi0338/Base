package com.newzkl.platform.base.biz.finance.model.purse.vo;


import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import com.newzkl.platform.base.common.ddd.model.enums.finance.EarningsEnum;
import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author niu
 * @description: 账户变动记录vo
 * @date 2023/12/23 16:38
 */
@Data
public class AccountPurseAlterRecordVO extends BaseRes {

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 客户头像
     */
    private String accountHead;

    /**
     * 账户类型
     */
    private PurseEnum.Type purseType;

    /**
     * 1 进账 2 出账 财务用户类型
     * 客户类型
     */
    private PurseEnum.User accountType;

    /**
     * 账号修改类型  1 进账 2 出账
     *
     */
    private PurseEnum.AlterType alterType;

    /**
     * 分润修改类型  1 进账 2 出账
     *
     */
    private EarningsEnum.PurseAlterTypeEnum earningAlterType;

    /**
     * 金额
     *
     * <p>资金科目为实际金额 (元字符串); <b>商品位流水为展示口径</b>: 库中 1 席存 1 分,
     * 出参放大为「100 分 = 1 席」(即 1.00 = 1 个), 见 {@link #seatNum}。</p>
     */
    private Money amount;

    /**
     * 商品位个数 (整型, 仅 {@link PurseEnum.Type#GOODS_SEAT} 流水有值)
     *
     * <p>库中按 1 分 = 1 个存储; 本字段为原始个数 (= 存储分值), 供前端直接展示;
     * 非商品位流水为 null。</p>
     */
    private Integer seatNum;

    /**
     * 算力值 (整型, 仅 {@link PurseEnum.Type#COMPUTING} 流水有值)
     *
     * <p>库中按 1 分槽位 = 1 个算力存储; 本字段为算力整值, 供前端直接展示,
     * 同时 {@code amount} 置空, 避免算力值被误读为人民币金额; 非算力流水为 null。</p>
     */
    private Long computingNum;

    /**
     * 上链次数 (整型, 仅 {@link PurseEnum.Type#BLOCK_CHAIN} 流水有值)
     *
     * <p>库中按 1 分槽位 = 1 次存储; 本字段为次数整值, 供前端直接展示,
     * 同时 {@code amount} 置空, 避免次数被误读为人民币金额; 非链账户流水为 null。</p>
     */
    private Integer timesNum;

    /**
     * 关联记录id (数值主键, 如 spuId)
     */
    private Long joinRecordId;

    /**
     * 字符串关联键 (如支付单号 tradeNo), 与 joinRecordId 互补
     */
    private String joinRecordKey;

    /**
     * 备注或记录
     */
    private String remark;

    public LocalDateTime getTime() {
        return createTime;
    }
}
