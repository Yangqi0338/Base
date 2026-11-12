package com.newzkl.platform.base.biz.market.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.core.mybatis.handler.IEnumCommaListTypeHandler;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.enums.market.PackageEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.ColumnDefault;
import org.dromara.autotable.annotation.Index;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

import java.util.List;

/**
 * 通用套餐(virtual_package)持久化对象
 *
 * <p>席位 / 算力 / 上链次数三类套餐共用一张表: 类型只决定额度单位与目标钱包科目,
 * 额度、赠送、可售身份、限购、有效期、结算方式均为配置项</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(autoResultMap = true)
@TableIndexes({
        @TableIndex(name = "uk_package_code", type = IndexTypeEnum.UNIQUE, fields = {"packageCode", "delFlag"}),
        @TableIndex(name = "uk_type_name", type = IndexTypeEnum.UNIQUE, fields = {"packageType", "packageName", "delFlag"}),
        @TableIndex(name = "type_state_sort", fields = {"packageType", "state", "sort"})
})
public class VirtualPackageDO extends BaseDO {

    /**
     * 套餐编码
     */
    @BusinessCode(BusinessType.VIRTUAL_PACKAGE)
    private String packageCode;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 套餐类型: 1 席位 / 2 算力 / 3 上链次数
     */
    private PackageEnum.Type packageType;

    /**
     * 套餐角标文案
     */
    private String badgeText;

    /**
     * 套餐描述
     */
    private String packageDescribe;

    /**
     * 基础额度 (单位由套餐类型决定: 个 / 算力 / 次)
     */
    private Long baseQuota;

    /**
     * 赠送额度 (与基础额度同单位, 可为 0)
     */
    @ColumnDefault("0")
    private Long giftQuota;

    /**
     * 套餐现价 (元, 0 表示免费)
     */
    private Money packagePrice;

    /**
     * 划线原价 (元, 空或 0 表示不展示)
     */
    private Money originalPrice;

    /**
     * 额度单价 (元/单位, 结算模式为按单价折算时必填)
     */
    private Money quotaUnitPrice;

    /**
     * 结算模式: 1 额度直入槽位 / 2 额度按单价折算
     */
    private PackageEnum.SettlementMode settlementMode;

    /**
     * 可售身份集合 (逗号拼接, 如 1001,1002)
     */
    @TableField(typeHandler = IEnumCommaListTypeHandler.class)
    private List<AccountEnum.Identity> saleScope;

    /**
     * 限购数量 (null 表示不限购)
     */
    private Integer purchaseLimit;

    /**
     * 限购维度: 1 账号+套餐 / 2 账号+类型
     */
    private PackageEnum.LimitDimension limitDimension;

    /**
     * 有效期小时数 (null 表示永久有效)
     */
    private Integer validityHours;

    /**
     * 展示排序 (同类型内升序)
     */
    @ColumnDefault("0")
    private Integer sort;

    /**
     * 状态: 是/否, 落库 1/0
     */
    @Index
    private CommonEnum.YesOrNo state;
}
