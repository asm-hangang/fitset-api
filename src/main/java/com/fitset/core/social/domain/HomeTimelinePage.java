package com.fitset.domain.social.feed.timeline;

import com.fitset.domain.social.feed.FeedCard;
import java.util.List;

public record HomeTimelinePage(List<FeedCard> cards, boolean hasNext) {

    public HomeTimelinePage {
        cards = List.copyOf(cards);
    }
}
