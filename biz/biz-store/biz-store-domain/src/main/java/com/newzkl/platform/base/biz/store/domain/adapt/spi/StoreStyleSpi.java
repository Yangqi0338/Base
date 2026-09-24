package com.newzkl.platform.base.biz.store.domain.adapt.spi;

import com.newzkl.platform.base.biz.store.model.store.entity.StoreStyle;

public interface StoreStyleSpi {
    StoreStyle copyStyle(String storeStyle);

    StoreStyle selectByCode(String styleCode);
}
