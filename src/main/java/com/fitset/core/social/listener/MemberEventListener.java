package com.fitset.core.social.listener;

import com.fitset.core.social.facade.MemberFacade;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MemberEventListener {

    private final MemberFacade memberFacade;

    @EventListener
    @Order(UserWithdrawnEvent.SOCIAL_ORDER)
    public void deleteAllOf(UserWithdrawnEvent event) {
        memberFacade.deleteAllOf(event.userId());
    }
}
