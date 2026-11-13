package com.newzkl.platform.base.biz.user.model.relation.res;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户个人主页信息
 *
 * @author KC
 */
@Data
public class UserHomePageRes implements Serializable {

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String head;

    /**
     * 个人主页背景图
     */
    private String backgroundImg;

    /**
     * 当前用户是否已关注该用户
     * @ext 未登录或查看自己时为 false
     */
    private Boolean isFollowed;

    /**
     * 关注数
     */
    private Integer followingCount;

    /**
     * 粉丝数
     */
    private Integer followerCount;

    /**
     * 是否已开店
     */
    private Boolean hasStore;

    /**
     * 门店信息
     * @ext 未开店时为 null
     */
    @JsonUnwrapped(prefix = "store")
    private StoreInfo storeInfo;

    /**
     * 获赞数
     * @ext 按被操作对象发布者维度统计, 无记录为 0
     */
    private Integer likeCount;

    /**
     * 门店信息
     */
    @Data
    public static class StoreInfo implements Serializable {

        /**
         * 门店ID
         */
        private Long storeId;

        /**
         * 门店名称
         */
        private String storeName;

        /**
         * 门店LOGO
         */
        private String storeLogo;
    }
}