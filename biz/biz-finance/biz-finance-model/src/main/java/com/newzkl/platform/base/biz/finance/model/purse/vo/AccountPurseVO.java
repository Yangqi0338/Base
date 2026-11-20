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
     * 赠送额度 (剩余赠送部分)
     *
     * <p>仅商品位/算力/上链次数科目有值, 由 ext.expireTimes 中的 GIFT 明细汇总,
     * 包含限时与永久赠送; 基础额度 = amount - giftAmount</p>
     */
    private Money giftAmount;

    /**
     * 开户时间
     */
    private LocalDateTime createTime;
}
