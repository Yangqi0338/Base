package com.newzkl.platform.base.biz.content.facade;

import com.newzkl.platform.base.biz.content.facade.model.MaterialFileRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialFileRpcQuery1;
import com.newzkl.platform.base.biz.content.facade.model.MaterialFileVO;

import java.util.List;

/**
 * 素材库跨域服务
 *
 * <p>向素材库外部提供两项能力: 「平台存储域归属校验 + 回读对象信息」与「AI 来源素材是否已登记」;
 * 地址非平台存储域、对象不存在或存储侧不可访问由实现抛业务异常, 查询一律按账号隔离</p>
 *
 * @author Reach
 */
public interface MaterialFileFacade {

    /**
     * 校验素材地址并回读文件信息
     *
     * @param query 查询入参(素材地址)
     * @return 服务端认定的对象键、大小与格式
     */
    MaterialFileVO verify(MaterialFileRpcQuery query);

    /**
     * 批量判定 AI 来源业务号是否已登记为素材
     *
     * @param query 查询入参
     * @return 已登记的业务号集合, 去重
     */
    List<String> registeredSourceBizNos(MaterialFileRpcQuery1 query);
}