package com.fitset.core.social.listener;

import com.fitset.core.social.service.CommentService;
import com.fitset.global.event.CommentReportResolvedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CommentRemovalEventListener {

    private final CommentService commentService;

    @EventListener
    public void deleteReportedComment(CommentReportResolvedEvent event) {
        commentService.deleteReportedComment(event.commentId());
    }
}
