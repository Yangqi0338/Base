package com.newzkl.platform.base.biz.account.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import com.newzkl.platform.base.common.ddd.model.enums.account.PersonalEnum;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCode;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import lombok.Data;
import org.dromara.mpe.autotable.annotation.UniqueIndex;

import java.time.LocalDate;

/**
 * c端客户
 *
 * @author fang
 */
@Data
@TableName(autoResultMap = true)
public class MemberDO extends BaseDO {
    /**
     * 会员编号
     */
    @UniqueIndex(name = "uk_member_no")
    @BusinessCode(BusinessType.MEMBER_NO)
    private String memberNo;

    /**
     * 用户名称
     */
    private String name;
    /**
     * 背景图
     */
    private String backgroundImg;
    /**
     * 性别
     */
    private PersonalEnum.Gender gender;
    /**
     * 生日
     */
    private LocalDate birthday;
    /**
     * 常住地
     * @ext 省份, 城市, 区县
     */
    private String residence;

    /**
     * 微信ID
     */
    private String wxId;
    /**
     * openId
     */
    private String openId;
    /**
     * unionId
     */
    private String unionId;
    /**
     * 渠道商ID
     */
    private Long channelId;
}