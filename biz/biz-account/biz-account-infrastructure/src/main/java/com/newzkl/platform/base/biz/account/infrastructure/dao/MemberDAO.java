package com.newzkl.platform.base.biz.account.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.newzkl.platform.base.biz.account.infrastructure.entity.MemberDO;
import com.newzkl.platform.base.biz.account.model.req.MemberQuery;
import com.newzkl.platform.base.biz.account.model.vo.OrderMemberVO;
import com.newzkl.platform.base.common.core.mybatis.support.BaseLambdaQueryWrapper;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * c端客户
 *
 * @author fang
 */
@Mapper
public interface MemberDAO extends BaseMapper<MemberDO> {

    default OrderMemberVO orderMemberVO(Long memberId) {
        MemberDO row = selectOne(getLwById(memberId).select(MemberDO::getId, MemberDO::getChannelId));
        return row == null ? null : TransferUtils.transfer(row, OrderMemberVO.class);
    }

    default List<MemberDO> selectMemberByAccountId(Long accountId) {
        return selectList(getLwById(accountId));
    }

    default MemberDO validByAccountId(Long accountId) {
        return selectOne(getLwById(accountId));
    }

    /** ID 必须参与过滤，避免空入参退化为全表查询。 */
    private BaseLambdaQueryWrapper<MemberDO> getLwById(Long id) {
        BaseLambdaQueryWrapper<MemberDO> lw = getLw(new MemberQuery());
        lw.eq(MemberDO::getId, id);
        return lw;
    }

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

    /** 仅给未注销且仍为空号的会员补号，逻辑删除条件由 MyBatis Plus 追加。 */
    default int assignMemberNo(Long id, String memberNo) {
        return update(null, Wrappers.lambdaUpdate(MemberDO.class)
                .set(MemberDO::getMemberNo, memberNo)
                .eq(MemberDO::getId, id)
                .isNull(MemberDO::getMemberNo));
    }

    /** 条件更新未命中时用当前读取得并发写入的编号。 */
    default String currentMemberNo(Long id) {
        MemberDO row = selectOne(getLwById(id).select(MemberDO::getMemberNo).last("FOR UPDATE"));
        return row == null ? null : row.getMemberNo();
    }

    /** 修补任务按唯一索引翻页，沿用 MyBatis Plus 逻辑删除过滤。 */
    default List<String> activeNumbersAfter(String cursor) {
        return selectList(getLw(new MemberQuery()).select(MemberDO::getMemberNo)
                .gt(MemberDO::getMemberNo, cursor).orderByAsc(MemberDO::getMemberNo).last("LIMIT 5000"))
                .stream().map(MemberDO::getMemberNo).toList();
    }
}
