package com.newzkl.platform.base.common.core.sms;

import com.newzkl.platform.base.common.core.model.enums.SmsEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 短信验证码发送请求
 */
@Data
public class CodeReq {

    /**
     * 手机号
     */
    @NotBlank
    private String phone;

    /**
     * 类型
     */
    @NotNull
    private SmsEnum.Type type;

    /**
     * 模板变量参数列表
     */
    private List<String> params;

    /**
     * 短信模板ID
     */
    private String templateId;

    /**
     * 客户端 IP (服务端填充)
     * @ext 由入口层从请求头/连接信息解析后回填, 仅用于发送限流; 客户端传值会被入口层覆盖
     */
    @Size(max = 64)
    private String ip;

}
