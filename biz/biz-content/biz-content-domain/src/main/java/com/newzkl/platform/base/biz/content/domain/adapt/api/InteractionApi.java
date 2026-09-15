package com.newzkl.platform.base.biz.content.domain.adapt.api;

import java.util.List;
import java.util.Set;

public interface InteractionApi {
    Set<Long> batchIsFollowed(Long currentUserId);

    Set<Long> batchVideoIsLike(Long currentUserId);
}
