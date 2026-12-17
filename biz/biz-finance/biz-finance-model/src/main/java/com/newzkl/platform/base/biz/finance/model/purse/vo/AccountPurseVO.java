package com.newzkl.platform.base.biz.finance.model.purse.vo;

import com.newzkl.platform.base.common.ddd.model.enums.finance.PurseEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author niu
 * @description: 客户账户vo对象
 * @date 2023/12/18 14:58
 */
@Data
public class AccountPurseVO {

    /**
     * 客户id
     */
    private Long accountId;

    /**
     * 客户名称
     */
    private String accountName;

    /**
     * 名称
     */
    private String name;
    /**
     * 头像
     */
    private String headImg;

    /**
     * 账户类型
     */
    private PurseEnum.Type purseType;

    /**
     * 客户类型, 取值见 {@code PurseEnum.FinanceUser} (1 进账 2 出账)
     */
    private PurseEnum.User accountType;

    /**
     * 账户余额
     */
    private Money amount;

    /**
     * 累计账户余额
     */
    private Money totalAmount;

    /**
     * 商品位个数 (整型, 仅 {@link PurseEnum.Type#GOODS_SEAT} 账户有值)
     *
     * <p>商品位账户复用 {@code amount}(Money) 装个数, 口径为 <b>1 分 = 1 个</b>:
     * 5 个商品位落库为 5 分, 出参 {@code amount="0.05"} 元字符串、{@code seatNum=5}。
     * 前端直接取本字段展示, 不再根据 Money 自行换算; 非商品位账户为 null。</p>
     */
    private Integer seatNum;

    /**
     * 算力余额 (整型, 仅 {@link PurseEnum.Type#COMPUTING} 账户有值)
     *
     * <p>算力账户复用 {@code amount}(Money) 装算力整值, 口径为 <b>1 分 = 1 个算力</b>:
     * 出参仅下发本整型字段, 同时清空 {@code amount}/{@code totalAmount},
     * 杜绝前端把算力值误读为人民币金额; 非算力账户为 null。</p>
     */
    private Long computingNum;

    /**
     * 限时额度 (可用总额中的限时部分)
     *
     * <p>{@code amount} 为可用总额, 本字段是其中带到期时间的部分, 不能与
     * {@code amount} 重复相加; 扣减按到期时间升序核销, 非限时科目为 null。</p>
     */
    private Money termAmount;

    /**
     * 赠送额度 (可用总额中的赠送部分)
     *
     * <p>按赠送明细汇总, 基础额度 = {@code amount} - 本字段; 无赠送明细时为 0。</p>
     */
    private Money giftAmount;

    /**
     * 待入账金额 (分佣记录中尚未入账的金额)
     *
     * <p>口径为分佣记录表 state=WAIT_ENTRY 的金额合计, 余额科目 sum 余额奖励、CCI 科目 sum CCI 奖励,
     * 按当前账户过滤; 无记录返回 0; 仅余额/CCI 科目返回, 其余科目为 null。</p>
     */
    private Money pendingEntryAmount;

    /**
     * 提现中金额 (审核中的提现申请合计)
     *
     * <p>口径为转出申请表 audit_state=AUDITING 的申请金额合计, 无记录返回 0;
     * 仅余额科目返回, 其余科目 (含 CCI) 为 null。</p>
     */
    private Money withdrawAuditingAmount;

    /**
     * 已提现金额 (通过打款的提现申请合计)
     *
     * <p>口径为转出申请表 audit_state=SUCCESS 的申请金额合计, 不扣手续费, 无记录返回 0;
     * 仅余额科目返回, 其余科目 (含 CCI) 为 null。</p>
     */
    private Money withdrawPassedAmount;

    /**
     * 已使用金额 (累计支出合计)
     *
     * <p>口径为累计入账总额减当前余额 ({@code totalAmount - amount}), 统计方向为支出:
     * 转赠转出与组合支付扣款计入, 返还入账自动冲抵; 支付冻结中的金额在冻结期间暂计入, 解冻/扣款后归位;
     * 仅 CCI 科目返回, 其余科目为 null。</p>
     */
    private Money usedAmount;

    /**
     * 开户时间
     */
    private LocalDateTime createTime;
}
