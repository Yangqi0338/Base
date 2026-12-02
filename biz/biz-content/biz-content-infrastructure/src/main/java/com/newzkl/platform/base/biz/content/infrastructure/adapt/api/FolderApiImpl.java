package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.domain.adapt.api.FolderApi;
import com.newzkl.platform.base.biz.content.model.event.MaterialFolderCountEvent;
import com.newzkl.platform.base.biz.sys.facade.FolderFacade;
import com.newzkl.platform.base.biz.sys.facade.model.FolderRpcQuery;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import com.newzkl.platform.base.common.ddd.infrastructure.rpc.RpcReference;
import com.newzkl.platform.base.common.ddd.model.enums.sys.FolderEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 素材文件夹出站端口实现
 *
 * @author KC
 */
@Slf4j
@Component
public class FolderApiImpl implements FolderApi {

    @RpcReference
    private FolderFacade folderFacade;

    @Override
    public Long resolve(Long accountId, Long folderId) {
        return folderFacade.resolveFolderId(FolderRpcQuery.of(accountId, FolderEnum.Type.MATERIAL, folderId));
    }

    @Override
    public void publishCount(Long accountId, Map<Long, Integer> deltas) {
        if (accountId == null || deltas == null || deltas.isEmpty()) {
            return;
        }
        List<MaterialFolderCountEvent.Item> items = deltas.entrySet().stream()
                .filter(entry -> entry.getKey() != null && entry.getValue() != null && entry.getValue() != 0)
                .map(entry -> new MaterialFolderCountEvent.Item(entry.getKey(), entry.getValue()))
                .toList();
        if (items.isEmpty()) {
            return;
        }
        MQUtil.send(MQ.Tag.FOLDER_COUNT_EVENT, new MaterialFolderCountEvent(accountId, items));
        log.info("素材文件夹计数事件已投递 tag={} accountId={} items={}", MQ.Tag.FOLDER_COUNT_EVENT, accountId, items);
    }
}
