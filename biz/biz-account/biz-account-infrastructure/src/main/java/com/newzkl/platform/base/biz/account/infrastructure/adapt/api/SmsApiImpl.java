package com.newzkl.platform.base.biz.account.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.account.domain.adapt.api.SmsApi;
import com.newzkl.platform.base.common.core.model.enums.SmsEnum;
import com.newzkl.platform.base.common.core.model.exception.ThrowsException;
import com.newzkl.platform.base.common.core.redis.model.req.VerificationCodeReq;
import com.newzkl.platform.base.common.core.redis.utils.SmsMethod;
import com.newzkl.platform.base.common.core.utils.common.TransferUtils;
import com.newzkl.platform.base.common.ddd.model.constant.AccountErrorCode;
import org.springframework.stereotype.Service;

@Service("accountSmsApi")
public class SmsApiImpl implements SmsApi {

    @Override
    public void destroyUser(String username, String code) {
        VerificationCodeReq verificationCodeReq = new VerificationCodeReq();
        verificationCodeReq.setCode(code);
        verificationCodeReq.setPhone(username);
        verificationCodeReq.setType(SmsEnum.Type.DESTROY_USER);
        boolean isRight = SmsMethod.verificationCode(verificationCodeReq);
        ThrowsException.isFalse(isRight, AccountErrorCode.CODE_ERROR);
    }

    @Override
    public void imDel(String phone, String code) {
        VerificationCodeReq verificationCodeReq = new VerificationCodeReq();
        verificationCodeReq.setCode(code);
        verificationCodeReq.setPhone(phone);
        verificationCodeReq.setType(SmsEnum.Type.IM_DEL);
        boolean isRight = SmsMethod.verificationCode(verificationCodeReq);
        ThrowsException.isFalse(isRight, AccountErrorCode.CODE_ERROR);
    }
}
