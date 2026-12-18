package com.newzkl.platform.base.biz.account.model.invitetree.req;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import lombok.Data;

import java.util.List;

/**
 * 邀请树查询
 *
 * <p>邀请树闭包表的筛选条件: 祖先/后代/深度区间/启用状态, 各条件全部可空, 空条件不参与过滤</p>
 *
 * @author noah
 */
@Data
public class InviteTreeQuery {

    /**
     * 祖先账号id
     */
    private Long ancestorId;

    /**
     * 后代账号id
     */
    private Long descendantId;

    /**
     * 后代账号id集合
     */
    private List<Long> descendantIdList;

    /**
     * 深度下限(含)
     */
    private Integer minDepth;

    /**
     * 深度上限(含)
     */
    private Integer maxDepth;

    /**
     * 是否启用
     * @ext 是=有效邀请关系, 否=已停用(换绑扩展位)
     */
    private CommonEnum.YesOrNo enable;
}
