package com.newzkl.platform.base.biz.account.infrastructure.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.core.mybatis.entity.BaseDO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.autotable.annotation.PrimaryKey;
import org.dromara.autotable.annotation.TableIndex;
import org.dromara.autotable.annotation.TableIndexes;
import org.dromara.autotable.annotation.enums.IndexTypeEnum;

/**
 * 邀请树持久化对象
 *
 * <p>邀请关系闭包表: 每个后代账号与其全部祖先各存一条边, depth=1 即直接邀请人。
 * 树以账号id为节点(端无关), 同一账号全端共享一条邀请链</p>
 *
 * @author noah
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(autoResultMap = true)
@TableIndexes({
        // 同一对邀请关系唯一, 逻辑删除后置 NULL 以便重建同组合
        @TableIndex(name = "uk_anc_desc", type = IndexTypeEnum.UNIQUE,
                fields = {"ancestorId", "descendantId", "delFlag"}),
        // 一人一条链: 同一后代同一深度至多一个祖先
        @TableIndex(name = "uk_desc_depth", type = IndexTypeEnum.UNIQUE,
                fields = {"descendantId", "depth", "delFlag"}),
        // 团队计数与代际查询主索引
        @TableIndex(name = "idx_anc_depth", fields = {"ancestorId", "depth"})
})
public class InviteTreeDO extends BaseDO {

    /**
     * 主键ID
     */
    @PrimaryKey
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 祖先账号id(邀请人方向)
     */
    private Long ancestorId;

    /**
     * 后代账号id(被邀请人方向)
     */
    private Long descendantId;

    /**
     * 深度
     * @ext 1=直接邀请人(直推), 2=间推一代, 依次递增
     */
    private Integer depth;

    /**
     * 是否启用
     * @ext 是=有效邀请关系, 否=已停用(换绑扩展位)
     * @see CommonEnum.YesOrNo
     */
    private CommonEnum.YesOrNo enable;
}
