package com.newzkl.platform.base.biz.user.model.team.enums;

/**
 * 团队明细口径
 *
 * <p>我的团队页 明细列表 Tab 口径: 直推 = 我直接邀请的账号; 间推 = 我的下级邀请的人, 即 我→A→B 中的 B, 只算第 2 层</p>
 *
 * @author noah
 */
public enum TeamTypeEnum {

    /**
     * 直推
     */
    DIRECT(1, "直推"),

    /**
     * 间推
     */
    INDIRECT(2, "间推");

    /**
     * 编码
     */
    private final Integer code;

    /**
     * 描述
     */
    private final String desc;

    TeamTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 取编码
     *
     * @return 编码
     */
    public Integer getCode() {
        return code;
    }

    /**
     * 取描述
     *
     * @return 描述
     */
    public String getDesc() {
        return desc;
    }

    /**
     * 按编码解析
     *
     * @param code 编码 (可空)
     * @return 口径枚举, 空/非法按直推
     */
    public static TeamTypeEnum of(Integer code) {
        if (code == null) {
            return DIRECT;
        }
        for (TeamTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return DIRECT;
    }
}
