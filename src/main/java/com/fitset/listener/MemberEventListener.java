package com.fitset.listener;

import com.fitset.domain.social.member.MemberEventService;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MemberEventListener {

    private final MemberEventService memberEventService;

    @EventListener
    @Order(UserWithdrawnEvent.SOCIAL_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        memberEventService.deleteAllOf(event.userId());
    }
}
