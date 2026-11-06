package com.fitset.domain.user.profile;

import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.option.UserAvoidedMuscleRepository;
import com.fitset.domain.user.option.UserSettingRepository;
import com.fitset.global.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileEventService {

    private final BodyWeightHistoryRepository bodyWeightHistoryRepository;
    private final UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    private final UserSettingRepository userSettingRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;

    @EventListener
    @Order(UserWithdrawnEvent.USER_ORDER)
    @Transactional
    public void deleteAllOf(UserWithdrawnEvent event) {
        bodyWeightHistoryRepository.deleteAllByUserId(event.userId());
        userAvoidedMuscleRepository.deleteAllByUserId(event.userId());
        userSettingRepository.deleteByUserId(event.userId());
        userProfileRepository.deleteByUserId(event.userId());
        eventPublisher.publishEvent(new UserProfileChangedEvent(event.userId()));
    }
}
