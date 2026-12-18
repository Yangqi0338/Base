package com.newzkl.platform.base.common.core.utils.generator;

import com.newzkl.platform.base.common.core.utils.generator.random.AvatarGenerator;
import com.newzkl.platform.base.common.core.utils.generator.random.RandomDigitGenerator;
import com.newzkl.platform.base.common.core.utils.generator.random.UserNameGenerator;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务类型枚举
 *
 * @author fang
 */
@AllArgsConstructor
@Getter
public enum BusinessType {
    /* 门店 */
    STORE_SPECIAL_ZONE("STSZ", "门店专区"),
    STORE_STYLE("STS", "门店样式", DateTimeGenerator.simplateDateBuisnessCode()),
    STORE_STYLE_TEMPLATE("STT", "门店样式模板", new IdentityMixGenerator()),
    /* 席位 */
    SEAT_PACKAGE("SEP", "席位套餐"),
    VIRTUAL_PACKAGE("VP", "通用套餐"),
    /* 商品 */
    SPU("P", "商品", new DateTimeGenerator("yyMMddHHmm", 2)),
    SKU("", "SKU", new AppendGenerator()),
    /* 订单 */
    ORDER("O", "普通订单", new DateTimeGenerator()),
    ORDER_SKU("OSK", "普通SKU订单", new DateTimeGenerator()),
    ORDER_RECHARGE("OR", "充值订单", new SnowflakeGenerator()),
    ORDER_SEAT_PACKAGE("OSEP", "席位订单", new SnowflakeGenerator()),
    PAYMENT("P", "交易订单", new DateTimeGenerator()),
    ORDER_REFUND_RETURN("ORR", "售后订单", new SnowflakeGenerator()),
    ORDER_DELIVERY("OD", "发货单", new SnowflakeGenerator()),
    ORDER_COURSE("OC", "课程订单", new SnowflakeGenerator()),
    SETTLE_RECORD("SR", "结算单", new SnowflakeGenerator()),
    ROLL_OUT_APPLY("ROA", "转出申请单", new SnowflakeGenerator()),
    /* 课程 */
    COURSE_CATEGORY("CC", "课程分类"),
    COURSE("C", "课程"),
    LEARNING_CONTENT("NP", "学习内容"),
    /* 泽舟共建 */
    BRAND_COOP_APPLY("GC", "泽舟共建申请"),
    /* 供应链金融 */
    SCF_FINANCE_APPLY("SCF", "供应链金融申请"),
    /* 用户 */
    MEMBER_NO("U", "会员号", null, true),
    TENANT("", "租户", new RandomDigitGenerator()),
    USER_DEFAULT_AVATAR("", "默认头像", new AvatarGenerator()),
    USER_DEFAULT_NAME("", "默认用户名", new UserNameGenerator()),
    /* 素材 */
    Material("", "素材", new SnowflakeGenerator()),
    /* 活动 */
    CCI_ACTIVITY("CCA", "CCI分销活动", new DateTimeGenerator()),
    CCI_COMMISSION_RECORD("CCR", "CCI分佣记录", new SnowflakeGenerator()),
    /* 素材 */
    CDK("", "兑换码"),
    ;


    private final String prefix;
    private final String desc;
    private final Generator generator;
    /**
     * 是否走 id_generator 表 DB 号段发号
     */
    private final boolean dbSegment;

    BusinessType(String prefix, String desc) {
        this(prefix, desc, new DateTimeGenerator(), false);
    }

    BusinessType(String prefix, String desc, Generator generator) {
        this(prefix, desc, generator, false);
    }
}
