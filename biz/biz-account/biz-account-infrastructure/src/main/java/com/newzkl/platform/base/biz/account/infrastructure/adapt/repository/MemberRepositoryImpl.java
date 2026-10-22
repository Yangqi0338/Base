package com.newzkl.platform.base.biz.account.infrastructure.adapt.repository;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;

import com.newzkl.platform.base.common.ddd.model.vo.EditColumnVO;
import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.infrastructure.dao.MemberDAO;
import com.newzkl.platform.base.biz.account.infrastructure.entity.MemberDO;
import com.newzkl.platform.base.biz.account.model.req.MemberQuery;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * c端客户
 *
 * @author fang
 */
@Repository
@RequiredArgsConstructor
public class MemberRepositoryImpl extends RepositorySupport implements MemberRepository {

    private final MemberDAO memberDAO;

    @Override
    public Long memberSave(MemberVO member) {
        MemberDO memberDO = TransferUtils.transfer(member, MemberDO::new);
        memberDAO.insert(memberDO);
        return memberDO.getId();
    }

    @Override
    public int memberEdit(MemberVO member) {
        MemberDO memberDO = TransferUtils.transfer(member, MemberDO::new);
        return memberDAO.updateById(memberDO);
    }

    @Override
    public int memberDelete(List<Long> memberIdList) {
        return memberDAO.deleteByIds(memberIdList);
    }

    @Override
    public void memberEdit(List<EditColumnVO> columnList, Long id) {
        MemberQuery query = new MemberQuery();
        query.setId(id);
//        memberDAO.columnByQuery(columnList, query);
    }

    @Override
    public MemberVO member(Long memberId) {
        MemberDO memberDO = memberDAO.selectById(memberId);
        return TransferUtils.transfer(memberDO, MemberVO.class);
    }

    @Override
    public List<MemberVO> selectMemberByAccountId(Long accountId) {
        MemberQuery query = new MemberQuery();
        query.setId(accountId);
        List<MemberDO> memberDOList = memberDAO.selectList(memberDAO.getLw(query));
        return TransferUtils.transfers(memberDOList, MemberVO.class);
    }

    @Override
    public List<MemberVO> selectMemberByAccountIdList(List<Long> accountIdList) {
        List<MemberDO> memberDOList = memberDAO.selectByIds(accountIdList);
        return TransferUtils.transfers(memberDOList, MemberVO.class);
    }

}
