package com.newzkl.platform.base.biz.account.model.assembler;


import com.newzkl.platform.base.biz.account.model.auth.req.IdentityCustomSaveReq;
import com.newzkl.platform.base.biz.account.model.auth.req.IdentitySaveReq;
import com.newzkl.platform.base.biz.account.model.req.*;
import com.newzkl.platform.base.biz.account.model.res.*;
import com.newzkl.platform.base.biz.account.model.vo.*;
import com.newzkl.platform.base.common.ddd.facade.IdentityRegisterRpcReq;
import com.newzkl.platform.base.common.ddd.model.BaseAssembler;
import com.newzkl.platform.base.common.ddd.model.BaseConvert;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Mappings;

import java.util.List;

/**
 * 用户账号
 *
 * @author fang
 */
@Mapper(componentModel = "spring", uses = {BaseConvert.class})
public interface AccountAssembler extends BaseAssembler<AccountReq, AccountVO> {

    @Mappings({
            @Mapping(target = "yqm", ignore = true),
    })
    IdentitySaveReq do2SaveReq(AccountRes account);

    AccountQuery identityQuery2Query(IdentityAccountQuery identityAccountQuery);

    AccountQuery simpleQuery2Query(SimpleAccountQuery accountQuery);

    List<AccountStructureTreeVO> structure2TreeList(List<AccountStructureVO> accountStructureVOS);

    AccountRegisterRes vo2RegisterRes(AccountVO account);

    /* ==================== G6: AccountServiceImpl (model 内转换) ==================== */

    /**
     * 后台注册请求转 RPC 注册请求
     */
    IdentityRegisterRpcReq register2RpcReq(AdminRegisterIdentityReq req);

    /**
     * 后台注册请求转身份自定义保存请求
     */
    IdentityCustomSaveReq register2CustomSaveReq(AdminRegisterIdentityReq req);

    /**
     * 子账号保存请求转 RPC 注册请求
     */
    IdentityRegisterRpcReq subSave2RpcReq(SubAccountSaveReq req);

    /**
     * 子账号查询转内部查询
     */
    AccountQuery subQuery2Query(SubAccountQuery query);

    /**
     * 账号视图转子账号详情
     */
    SubAccountDetailRes vo2SubDetailRes(AccountVO account);

    /**
     * 账号视图转 APP 账号出参
     */
    AppAccountRes vo2AppAccountRes(AccountVO account);
}
