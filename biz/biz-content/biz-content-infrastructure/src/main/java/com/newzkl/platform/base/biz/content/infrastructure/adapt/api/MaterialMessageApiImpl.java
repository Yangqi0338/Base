package com.newzkl.platform.base.biz.content.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.content.domain.adapt.api.MaterialMessageApi;
import com.newzkl.platform.base.biz.content.model.event.MaterialEditEvent;
import com.newzkl.platform.base.common.core.mq.infrastructure.utils.MQUtil;
import com.newzkl.platform.base.common.core.mq.model.constant.MQ;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 素材业务事件出站适配器
 */
@Slf4j
@Component("materialMessageApi")
public class MaterialMessageApiImpl implements MaterialMessageApi {

    @Override
    public void publishEdit(Long materialId) {
        MQUtil.send(MQ.Tag.MATERIAL_EDIT_EVENT, new MaterialEditEvent(materialId));
        log.info("素材展示信息编辑事件已投递 tag={} materialId={}", MQ.Tag.MATERIAL_EDIT_EVENT, materialId);
    }
}
