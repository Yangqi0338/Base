package com.newzkl.platform.base.biz.sys.facade;

import com.newzkl.platform.base.biz.sys.facade.model.FolderRpcQuery;

/**
 * 文件夹跨域服务
 *
 * @author KC
 */
public interface FolderFacade {

    /**
     * 解析业务条目应落入的文件夹
     *
     * <p>folderId 为空返回默认文件夹(不存在则懒建); 非空时校验归属后原样返回</p>
     *
     * @param query 解析入参
     * @return 文件夹主键
     * @throws com.newzkl.platform.base.common.core.model.exception.BusinessException 文件夹不存在或不属于该账号
     */
    Long resolveFolderId(FolderRpcQuery query);
}
