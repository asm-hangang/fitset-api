package com.fitset.admin.metrics.domain;

import com.fitset.core.social.domain.FeedCount;
import java.util.List;
import java.util.UUID;

public record SocialMetricsSnapshot(
        MetricsPeriod period,
        DailyCounts feeds,
        DailyCounts comments,
        DailyCounts likes,
        DailyCounts follows,
        List<VisibilityCount> visibilities,
        List<FeedCount> mostLikedFeeds) {

    public List<UUID> topFeedIds() {
        return mostLikedFeeds.stream().map(FeedCount::feedId).toList();
    }
}
