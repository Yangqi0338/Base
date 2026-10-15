package com.newzkl.platform.base.biz.content.facade;

import com.newzkl.platform.base.biz.content.facade.model.MaterialFileRpcQuery;
import com.newzkl.platform.base.biz.content.facade.model.MaterialFileVO;

/**
 * 素材文件回读跨域服务
 *
 * <p>向素材库外部提供「平台存储域归属校验 + 回读对象信息」能力, 地址非平台存储域、
 * 对象不存在或存储侧不可访问由实现抛业务异常</p>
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
}