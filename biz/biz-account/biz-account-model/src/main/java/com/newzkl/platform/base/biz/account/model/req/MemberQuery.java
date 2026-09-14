package com.newzkl.platform.base.biz.account.model.req;


import com.newzkl.platform.base.common.core.model.money.Money;
import com.newzkl.platform.base.common.ddd.model.enums.account.PersonalEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * c端客户
 *
 * @author fang
 */
@Data
public class MemberQuery extends BizPageQuery {
    /**
     * 昵称
     */
    private String nickname;
    /**
     * 性别
     * @ext 0 未知 1 男 2 女; 无对应枚举, 保留 Integer
     */
    private PersonalEnum.Gender gender;
    /**
     * 生日
     */
    private LocalDate birthday;
    /**
     * 常住地-省份
     */
    private String residenceProvince;

    /**
     * 常住地-城市
     */
    private String residenceCity;
    /**
     * 常住地-区县
     */
    private String residenceDistrict;
    /**
     * 统计：成交笔数
     */
    private Integer countDealNumber;
    /**
     * 统计：成交金额
     * @ext Money, 落库 BIGINT 分
     */
    private Money countDealAmount;
    /**
     * 渠道商ID
     */
    private Long channelId;
}
