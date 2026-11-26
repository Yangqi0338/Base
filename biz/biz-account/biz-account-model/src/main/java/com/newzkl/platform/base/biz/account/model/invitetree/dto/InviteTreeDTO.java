package com.newzkl.platform.base.biz.account.model.invitetree.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 邀请树边DTO
 *
 * <p>邀请关系闭包表的单条边: 祖先账号到后代账号的一条有向关系, depth=1 即直接邀请人(直推)。
 * 领域层与仓储层的收发载体, 不含持久化公共列</p>
 *
 * @author noah
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InviteTreeDTO implements Serializable {

    /**
     * 主键ID
     */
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
     * 边创建时间(即绑定时间)
     * @ext 读路径回填 (明细页邀请时间展示), 绑定写入不落该字段, 由持久层填充
     */
    private LocalDateTime createTime;
}
