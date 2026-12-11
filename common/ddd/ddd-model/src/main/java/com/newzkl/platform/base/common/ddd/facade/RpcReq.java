package com.newzkl.platform.base.common.ddd.facade;

import java.io.Serializable;

/**
 * Facade RPC 请求基类
 *
 * <p>统一 facade 入参的序列化契约。业务请求继承本类即可，不再逐个实现
 * {@link Serializable}。</p>
 *
 * @author KC
 */
public class RpcReq implements Serializable {

    private static final long serialVersionUID = 1L;
}
