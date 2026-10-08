package com.newzkl.platform.base.biz.store.domain.adapt.spi;

import com.newzkl.platform.base.biz.store.model.store.entity.StoreStyleInfo;

public interface StoreStyleSpi {

    StoreStyleInfo selectByCode(String styleCode);
}
