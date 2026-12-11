package com.newzkl.platform.base.biz.sys.model.folder.res;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.FolderEnum;
import com.newzkl.platform.base.common.ddd.model.res.BaseRes;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件夹查询结果
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FolderRes extends BaseRes {

    /**
     * 账号 ID
     */
    private Long accountId;

    /**
     * 文件夹业务类型
     */
    private FolderEnum.Type type;

    /**
     * 文件夹名称
     */
    private String name;

    /**
     * 图标地址
     */
    private String icon;

    /**
     * 条目数量
     * @ext 由业务域 MQ 增量维护
     */
    private Integer count;

    /**
     * 排序
     * @ext 升序
     */
    private Integer sort;

    /**
     * 是否默认文件夹
     * @ext 默认文件夹不可删除、不可改名
     */
    private CommonEnum.YesOrNo isDefault;
}
