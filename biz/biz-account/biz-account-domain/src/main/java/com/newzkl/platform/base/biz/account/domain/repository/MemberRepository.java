package com.newzkl.platform.base.biz.account.domain.repository;

import com.newzkl.platform.base.common.ddd.model.vo.EditColumnVO;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;

import java.util.List;

/**
 * c端客户
 *
 * @author fang
 */
public interface MemberRepository {

    Long memberSave(MemberVO member);

    int memberEdit(MemberVO member);

    int memberDelete(List<Long> memberIdList);

    void memberEdit(List<EditColumnVO> columnList, Long id);

    MemberVO member(Long memberId);

    List<MemberVO> selectMemberByAccountIdList(List<Long> accountIdList);

    /**
     * 获取会员编号，存量会员缺号时补发。
     *
     * @param memberId 会员账号标识
     * @return 会员编号，未找到有效会员时返回 null
     */
    String ensureMemberNo(Long memberId);
}
