package com.newzkl.platform.base.biz.sys.facade.model;

import com.newzkl.platform.base.common.ddd.model.enums.sys.FolderEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 文件夹解析入参
 *
 * @author KC
 */
@Data
public class FolderRpcQuery implements Serializable {

    /**
     * 账号 ID
     */
    @NotNull
    private Long accountId;

    /**
     * 文件夹业务类型
     */
    @NotNull
    private FolderEnum.Type type;

    /**
     * 文件夹主键
     * @ext 为空时解析为默认文件夹(不存在则懒建)
     */
    private Long folderId;

    /**
     * 构造解析入参
     *
     * @param accountId 账号 ID
     * @param type      文件夹业务类型
     * @param folderId  文件夹主键, 可空
     * @return 解析入参
     */
    public static FolderRpcQuery of(Long accountId, FolderEnum.Type type, Long folderId) {
        FolderRpcQuery query = new FolderRpcQuery();
        query.setAccountId(accountId);
        query.setType(type);
        query.setFolderId(folderId);
        return query;
    }
}
