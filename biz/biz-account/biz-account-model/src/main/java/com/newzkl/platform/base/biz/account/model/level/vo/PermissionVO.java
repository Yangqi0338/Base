package com.newzkl.platform.base.biz.account.model.level.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

/**
 * 等级权益值对象
 *
 * <p>通用权益 JSON, 具体键值由各权益场景约定, 本期不参与接口鉴权</p>
 *
 * @author KC
 */
@Data
public class PermissionVO implements Serializable {

    /**
     * 权益明细, 键值由各权益场景自定义
     */
    private Map<String, Object> config;
}
