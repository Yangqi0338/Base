package com.newzkl.platform.base.biz.account.application.service.impl;

import com.newzkl.platform.base.biz.account.application.service.UserQueryService;
import com.newzkl.platform.base.biz.account.domain.service.UserClientDomain;
import com.newzkl.platform.base.biz.account.model.vo.MemberVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * @author muc_fang
 * @Description: 会员查询服务实现(saas/1.0 移植版, 仅保留数字底座存证所需 memberVO)
 */
@RequiredArgsConstructor
@Service
public class UserQueryServiceImpl implements UserQueryService {

    private final UserClientDomain userDomain;

    @Override
    public MemberVO memberVO(Long memberId) {
        return userDomain.member(memberId);
    }
}
