package com.newzkl.platform.base.biz.course.model.lecturer.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.account.AccountEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 讲师分页查询
 *
 * @author KC
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class LecturerQuery extends BizPageQuery {

    /**
     * 讲师名称, 模糊查询
     */
    private String lecturerName;

    /**
     * 主体账号, 精确查询
     */
    private String mainAccount;

    /**
     * 主体账号ID集合, 精确查询
     */
    private List<Long> mainAccountIds;

    /**
     * 主体账号ID, 精确查询
     *
     * <p>按单一主体账号取讲师或做唯一性校验时使用; 为空不参与查询。</p>
     */
    private Long mainAccountId;

    /**
     * 排除的讲师主键
     *
     * <p>唯一性校验时排除自身, 为空不排除。</p>
     */
    private Long notId;

    /**
     * 讲师分类ID, 精确查询
     */
    private Long lecturerCategoryId;

    /**
     * 是否启用
     *
     * @ext 1-启用, 0-禁用; 为空查全部
     */
    private CommonEnum.YesOrNo isEnabled;

    /**
     * 是否金牌
     *
     * @ext 1-是, 0-否; 为空查全部
     */
    private CommonEnum.YesOrNo isTop;

    /**
     * 身份口径
     *
     * @ext 为空按 CHANNEL, PLATFORM 为学习中心发布人
     */
    private AccountEnum.Identity identity;
}
