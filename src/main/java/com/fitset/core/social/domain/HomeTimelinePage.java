package com.fitset.core.social.domain;

import java.util.List;

public record HomeTimelinePage(List<FeedCard> cards, boolean hasNext) {

    public HomeTimelinePage {
        cards = List.copyOf(cards);
    }
}
