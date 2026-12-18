package com.newzkl.platform.base.biz.account.infrastructure.adapt.repository;

import com.newzkl.platform.base.biz.account.domain.repository.MemberRepository;
import com.newzkl.platform.base.biz.account.infrastructure.dao.MemberDAO;
import com.newzkl.platform.base.biz.account.infrastructure.entity.MemberDO;
import com.newzkl.platform.base.biz.account.model.req.MemberQuery;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import com.newzkl.platform.base.common.core.mybatis.support.RepositorySupport;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.core.utils.generator.BusinessCodeUtil;
import com.newzkl.platform.base.common.core.utils.generator.BusinessType;
import com.newzkl.platform.base.common.ddd.model.vo.EditColumnVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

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
    private final MemberNoStockImpl stock;

    @Override
    @Transactional
    public Long memberSave(MemberVO member) {
        MemberDO memberDO = TransferUtils.transfer(member, MemberDO::new);
        // 忽略外部传号，由插入时的自动填充生成会员号。
        memberDO.setMemberNo(null);
        if (memberDAO.insert(memberDO) != 1 || memberDO.getMemberNo() == null) {
            throw new IllegalStateException("会员创建失败");
        }
        stock.confirm(memberDO.getMemberNo());
        member.setMemberNo(memberDO.getMemberNo());
        return memberDO.getId();
    }

    @Override
    public int memberEdit(MemberVO member) {
        MemberDO memberDO = TransferUtils.transfer(member, MemberDO::new);
        memberDO.setMemberNo(null);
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
    public List<MemberVO> selectMemberByAccountIdList(List<Long> accountIdList) {
        List<MemberDO> memberDOList = memberDAO.selectByIds(accountIdList);
        return TransferUtils.transfers(memberDOList, MemberVO.class);
    }

    @Override
    @Transactional
    public String ensureMemberNo(Long memberId) {
        MemberDO member = memberDAO.selectById(memberId);
        if (member == null || member.getMemberNo() != null) {
            return member == null ? null : member.getMemberNo();
        }
        String number = BusinessCodeUtil.generate(BusinessType.MEMBER_NO);
        if (memberDAO.assignMemberNo(memberId, number) != 1) {
            return memberDAO.currentMemberNo(memberId);
        }
        stock.confirm(number);
        return number;
    }

}
