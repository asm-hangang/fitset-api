package com.fitset.domain.user.profile;

import static org.mockito.Mockito.verify;

import com.fitset.domain.user.body.BodyWeightHistoryRepository;
import com.fitset.domain.user.option.UserAvoidedMuscleRepository;
import com.fitset.domain.user.option.UserSettingRepository;
import com.fitset.global.event.UserWithdrawnEvent;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("프로필 탈퇴 이벤트 서비스")
class ProfileEventServiceTest {

    @Mock BodyWeightHistoryRepository bodyWeightHistoryRepository;
    @Mock UserAvoidedMuscleRepository userAvoidedMuscleRepository;
    @Mock UserSettingRepository userSettingRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks ProfileEventService profileEventService;

    @Nested
    @DisplayName("탈퇴 이벤트를 받을 때")
    class DeleteAllOf {

        @Test
        @DisplayName("체중·기피 부위·설정·프로필을 지우고 작성자 캐시 무효화 이벤트를 발행한다")
        void deletesUserDataAndPublishesChanged() {
            UUID userId = UUID.randomUUID();

            profileEventService.deleteAllOf(new UserWithdrawnEvent(userId));

            verify(bodyWeightHistoryRepository).deleteAllByUserId(userId);
            verify(userAvoidedMuscleRepository).deleteAllByUserId(userId);
            verify(userSettingRepository).deleteByUserId(userId);
            verify(userProfileRepository).deleteByUserId(userId);
            verify(eventPublisher).publishEvent(new UserProfileChangedEvent(userId));
        }
    }
}
