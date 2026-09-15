package com.newzkl.platform.base.biz.user.facade;

import java.util.List;
import java.util.Set;

public interface InteractionFacade {
    Set<Long> batchIsFollowed(Long followerId);

    Set<Long> batchVideoIsLike(Long followerId);
}
