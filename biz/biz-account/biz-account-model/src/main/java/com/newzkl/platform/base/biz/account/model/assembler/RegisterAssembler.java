package com.newzkl.platform.base.biz.account.model.assembler;

import com.newzkl.platform.base.biz.account.model.req.AdminRegisterIdentityReq;
import com.newzkl.platform.base.biz.account.model.req.ChannelRegisterReq;
import com.newzkl.platform.base.biz.account.model.req.EmpRegisterReq;
import com.newzkl.platform.base.biz.account.model.req.MemberRegisterReq;
import com.newzkl.platform.base.common.ddd.model.BaseAssembler;
import com.newzkl.platform.base.common.ddd.model.BaseConvert;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * 注册请求转换器 — 专用注册 Req → 通用 AdminRegisterIdentityReq
 *
 * <p>三个端(会员/员工/渠道商)的注册入参字段高度重叠, MapStruct 同名自动映射。</p>
 *
 * @author KC
 */
@Mapper(componentModel = "spring", uses = {BaseConvert.class})
public interface RegisterAssembler extends BaseAssembler<MemberRegisterReq, AdminRegisterIdentityReq> {

    AdminRegisterIdentityReq empReq2AdminReq(EmpRegisterReq req);

    @Mapping(target = "state", ignore = true)
    AdminRegisterIdentityReq channelReq2AdminReq(ChannelRegisterReq req);
}
