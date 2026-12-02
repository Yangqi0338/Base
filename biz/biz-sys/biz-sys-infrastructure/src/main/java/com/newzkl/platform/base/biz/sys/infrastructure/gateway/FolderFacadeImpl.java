package com.newzkl.platform.base.biz.sys.infrastructure.gateway;

import com.newzkl.platform.base.biz.sys.domain.service.FolderDomain;
import com.newzkl.platform.base.biz.sys.facade.FolderFacade;
import com.newzkl.platform.base.biz.sys.facade.model.FolderRpcQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 文件夹跨域服务实现
 *
 * @author KC
 */
@Component
@RequiredArgsConstructor
public class FolderFacadeImpl implements FolderFacade {

    private final FolderDomain folderDomain;

    @Override
    public Long resolveFolderId(FolderRpcQuery query) {
        if (query.getFolderId() == null) {
            return folderDomain.defaultFolderId(query.getAccountId(), query.getType());
        }
        return folderDomain.require(query.getAccountId(), query.getType(), query.getFolderId()).getId();
    }
}
