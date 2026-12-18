package com.newzkl.platform.base.common.ddd.facade;

import lombok.Data;

import java.io.Serializable;

/**
 * 供应商登录页信息 VO
 *
 * <p>平台后台配置, 供应商登录页展示; 字典 {@code SUPPLIER_LOGIN_INFO(1019)} 存本对象 JSON</p>
 *
 * @author noah
 */
@Data
public class SupplierLoginInfoVO implements Serializable {

    /**
     * 系统标题
     *
     * <p>@ext 登录卡片标题, 如「欢迎使用数字中台系统」</p>
     */
    private String systemTitle;

    /**
     * 工作台名称
     *
     * <p>@ext 登录页左上角主标题</p>
     */
    private String workspaceName;

    /**
     * 工作台二级名称
     *
     * <p>@ext 登录页左上角副标题, 如「长策综合监理·校验全控」</p>
     */
    private String workspaceSubName;

    /**
     * 工作台 logo 图片地址
     */
    private String logo;
}
