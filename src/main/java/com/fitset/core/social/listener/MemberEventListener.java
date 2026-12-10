package com.fitset.core.social.listener;

import com.fitset.core.social.service.MemberService;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MemberEventListener {

    private final MemberService memberService;

    @EventListener
    @Order(UserWithdrawnEvent.SOCIAL_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        memberService.deleteAllOf(event.userId());
    }
}
