package com.fitset.core.social.controller;

import com.fitset.core.social.domain.Feed;
import com.fitset.core.support.AcceptanceTestSupport;
import java.util.UUID;

abstract class FeedAcceptanceSupport extends AcceptanceTestSupport {
    UUID workoutIdOf(UUID feedId) {
        return em.find(Feed.class, feedId).getWorkoutId();
    }
}
