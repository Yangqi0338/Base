package com.newzkl.platform.base.biz.auth.model.assembler;


import com.newzkl.platform.base.biz.auth.model.oauth.dto.AccountLoginLogDTO;
import com.newzkl.platform.base.biz.auth.model.oauth.res.AccountLoginLogRes;
import com.newzkl.platform.base.biz.auth.model.oauth.res.LoginAccountRes;
import com.newzkl.platform.base.common.ddd.facade.AccountRpcVO;
import org.mapstruct.Mapper;

/**
 * 用户账号
 *
 * @author fang
 */
@Mapper(componentModel = "spring")
public interface LoginAssembler {

    LoginAccountRes vo2LoginRes(AccountRpcVO account);

    AccountLoginLogRes loginLogVO2Res(AccountLoginLogDTO it);
}
