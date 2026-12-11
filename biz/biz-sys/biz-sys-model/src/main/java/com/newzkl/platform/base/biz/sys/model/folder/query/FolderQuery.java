package com.newzkl.platform.base.biz.sys.model.folder.query;

import com.newzkl.platform.base.common.core.model.enums.CommonEnum;
import com.newzkl.platform.base.common.ddd.model.enums.sys.FolderEnum;
import com.newzkl.platform.base.common.ddd.model.query.BizPageQuery;
import com.newzkl.platform.base.common.ddd.model.query.QuerySupport;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * 文件夹查询条件
 *
 * @author KC
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class FolderQuery extends BizPageQuery {

    /**
     * 文件夹业务类型
     */
    private FolderEnum.Type type;

    /**
     * 文件夹名称
     */
    private String name;

    /**
     * 是否默认文件夹
     */
    private CommonEnum.YesOrNo isDefault;

    /**
     * 排序字段
     */
    @AllArgsConstructor
    @Getter
    public enum SortField implements QuerySupport.SortField {
        /**
         * 默认文件夹优先, 再按 sort、id 升序
         */
        DEFAULT(-1, "is_default,sort,id", "DESC,ASC"),
        ;

        /**
         * 排序编码
         */
        private final Integer code;

        /**
         * 排序字段
         */
        private final String field;

        /**
         * 排序方向
         */
        private final String mode;
    }
}
