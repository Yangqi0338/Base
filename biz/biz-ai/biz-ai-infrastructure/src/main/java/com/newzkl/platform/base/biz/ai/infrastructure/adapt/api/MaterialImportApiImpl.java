package com.newzkl.platform.base.biz.ai.infrastructure.adapt.api;

import com.newzkl.platform.base.biz.ai.domain.adapt.api.MaterialImportApi;
import com.newzkl.platform.base.biz.content.facade.MaterialFileFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 素材库导入状态查询端口实现
 *
 * <p>素材库已迁至 content 域, 本类只做跨域适配: 经 {@code MaterialFileFacade} 查该账号已登记为素材的 AI 来源任务号;
 * 跨域仅在此触碰 content 域 facade</p>
 *
 * @author Reach
 */
@Component
@RequiredArgsConstructor
public class MaterialImportApiImpl implements MaterialImportApi {

    private final MaterialFileFacade materialFileFacade;

    @Override
    public List<String> importedTaskNos(Long accountId, List<String> taskNos) {
        return materialFileFacade.registeredSourceBizNos(accountId, taskNos);
    }
}
