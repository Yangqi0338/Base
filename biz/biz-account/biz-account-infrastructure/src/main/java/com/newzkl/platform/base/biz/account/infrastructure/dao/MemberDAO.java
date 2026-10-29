package com.newzkl.platform.base.biz.account.infrastructure.dao;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.newzkl.platform.base.biz.account.infrastructure.entity.MemberDO;
import com.newzkl.platform.base.biz.account.model.req.MemberQuery;
import com.newzkl.platform.base.biz.account.model.vo.OrderMemberVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * c端客户
 *
 * @author fang
 */
@Mapper
public interface MemberDAO extends BaseMapper<MemberDO> {

    OrderMemberVO orderMemberVO(@Param("memberId") Long memberId);


    List<MemberDO> selectMemberByAccountId(@Param("accountId") Long accountId);

    MemberDO validByAccountId(@Param("accountId") Long accountId);

    /**
     * 构建成员查询条件
     *
     * <p>原 {@code getLwByAccountId} 已并入: 成员 id 即账号 id, 由 {@link MemberQuery#getId()} 携带,
     * 为空时不追加该条件; 其余字段当前不参与条件组装。</p>
     *
     * @param query 查询条件
     * @return 查询条件
     */
    default BaseLambdaQueryWrapper<MemberDO> getLw(MemberQuery query) {
        BaseLambdaQueryWrapper<MemberDO> lw = new BaseLambdaQueryWrapper<>(MemberDO.class);
        lw.notNullEq(MemberDO::getId, query.getId());
        lw.orderBy(query);
        return lw;
    }
}
