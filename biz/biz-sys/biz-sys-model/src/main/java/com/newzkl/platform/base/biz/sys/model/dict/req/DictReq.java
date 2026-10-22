package com.newzkl.platform.base.biz.sys.model.dict.req;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 字典请求对象
 *
 * <p>sys 字典为通用键值存储, 保持枚举无关,
 * 由调用方 (各业务域/入口 starter) 自行组装 id/value/desc。</p>
 *
 * @author fang
 */
@Data
@NoArgsConstructor
public class DictReq {
    /**
     * 字典id
     */
    private Long id;
    /**
     * 字典业务键
     */
    private Long code;
    /**
     * 字典值
     */
    private String value;
    /**
     * 字典描述
     */
    private String desc;
}
