package com.newzkl.platform.base.biz.content.facade.model;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 素材文件回读查询入参
 *
 * <p>跨域调用方按素材地址发起平台存储域归属校验与对象信息回读</p>
 *
 * @author KC
 */
@Data
public class MaterialFileRpcQuery1 implements Serializable {

    /**
     * 账号 ID
     */
    @NotNull
    private Long accountId;

    /**
     * 来源业务号(生成任务号)列表
     */
    @NotEmpty
    private List<String> sourceBizNos;

    /**
     * 按素材地址构造查询入参
     *
     * @param accountId 素材地址
     * @param sourceBizNos 素材地址
     * @return 素材文件回读查询入参
     */
    public static MaterialFileRpcQuery1 of(Long accountId, List<String> sourceBizNos) {
        MaterialFileRpcQuery1 query = new MaterialFileRpcQuery1();
        query.setAccountId(accountId);
        query.setSourceBizNos(sourceBizNos);
        return query;
    }
}
