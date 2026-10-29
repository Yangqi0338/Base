package com.newzkl.platform.base.biz.content.model.query;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.newzkl.platform.base.common.ddd.model.enums.content.MaterialEnum;
import com.newzkl.platform.base.common.ddd.model.query.PageQuery;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 素材分页查询条件
 *
 * <p>图片库与视频库各查一次, 媒体类型必填</p>
 *
 * <p>账号、素材业务号、地址集合、来源业务号集合、主键集合与排序标记汇聚自
 * {@code MaterialDAO} 原 {@code getLwByPage}/{@code getLwByAccount}/{@code getLwByUrls}/
 * {@code getLwBySourceBizNos}/{@code getLwByMaterialNo}/{@code getLwByIdList}:
 * 集合为空时不追加对应条件, 排序标记非 true 时不追加排序。</p>
 *
 * @author Reach
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MaterialQuery extends PageQuery {

    /**
     * 媒体类型
     */
    @NotNull
    private MaterialEnum.MediaType mediaType;

    /**
     * 素材来源
     * @ext 可选过滤
     */
    private MaterialEnum.Source source;

    /**
     * 素材业务类型
     * @ext 分页按业务类型严格过滤: 为空只查普通素材, 非空按类型过滤
     */
    private MaterialEnum.BizType bizType;

    /**
     * 账号 ID
     * @ext 素材查询恒按账号隔离, 由仓储层填入, 为空时按等值匹配空账号
     */
    @JsonIgnore
    private Long accountId;

    /**
     * 素材业务号
     * @ext 汇聚自原 getLwByMaterialNo, 为空时不追加条件
     */
    private String materialNo;

    /**
     * 素材地址集合
     * @ext 汇聚自原 getLwByUrls, 为空时不追加条件
     */
    private List<String> urls;

    /**
     * 来源业务号集合
     * @ext 汇聚自原 getLwBySourceBizNos, 为空时不追加条件
     */
    private List<String> sourceBizNos;

    /**
     * 素材主键集合
     * @ext 汇聚自原 getLwByIdList, 为空时不追加条件
     */
    private List<Long> idList;

    /**
     * 是否按主键倒序
     * @ext 仅素材分页置为 true; 为空时不追加排序
     */
    @JsonIgnore
    private Boolean orderByIdDesc;

    /**
     * 校验分页边界
     *
     * <p>必须分页且每页不超过 100 条</p>
     *
     * @return 是否满足分页边界
     */
    @AssertTrue(message = "每页最多查询100条，且必须分页")
    public boolean isBoundedPage() {
        return !isNonPaged() && getPageSize() != null && getPageSize() <= 100;
    }
}
