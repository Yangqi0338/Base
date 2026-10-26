package com.newzkl.platform.base.biz.user.infrastructure.gateway.wechatma;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 微信小程序码配置
 *
 * <p>凭据与码图行为参数同段管理(Nacos {@code platform-share-config.yml} 的 {@code wx.ma}),
 * 值变更经 ConfigurationPropertiesRebinder 自动重绑定</p>
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "wx.ma")
public class WxMaConfig {

    /**
     * 小程序 AppID
     *
     * @ext 对应 Nacos 键 wx.ma.app-id
     */
    private String appId;

    /**
     * 小程序 AppSecret, 只经 Nacos 注入, 不进代码/日志
     *
     * @ext 对应 Nacos 键 wx.ma.secret
     */
    private String secret;

    /**
     * 小程序码跳转版本: release / trial / develop
     *
     * @ext 对应 Nacos 键 wx.ma.env-version, 开发体验期 trial, 上线 release; 放分环境 Data ID
     */
    private String envVersion = "trial";

    /**
     * 扫码落地页: 只能纯页面路径, <b>禁止带查询串</b>(微信 41030 invalid page);
     * 邀请参数由网关拼到 path query, 落地页 onLoad 直取
     *
     * @ext 对应 Nacos 键 wx.ma.page, 须与小程序真实页面路径一致
     */
    private String page = "pages/home/index";

    /**
     * 是否校验 page 已发布
     *
     * @ext 对应 Nacos 键 wx.ma.check-path, trial 期 false, 上线 true; 放分环境 Data ID
     */
    private boolean checkPath = false;

    /**
     * 码图宽度(px)
     *
     * @ext 对应 Nacos 键 wx.ma.width
     */
    private Integer width = 430;
}
