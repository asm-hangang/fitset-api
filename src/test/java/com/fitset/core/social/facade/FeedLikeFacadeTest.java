package com.fitset.core.social.facade;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.social.service.FeedLikeService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 좋아요 파사드")
class FeedLikeFacadeTest {

    @Mock
    FeedLikeService feedLikeService;

    @Mock
    ProfileService profileService;

    @InjectMocks
    FeedLikeFacade feedLikeFacade;

    private final UUID liker = UUID.randomUUID();
    private final UUID feedId = UUID.randomUUID();

    @Nested
    @DisplayName("피드에 좋아요를 누를 때")
    class LikeFeed {

        @Test
        @DisplayName("내 프로필을 확인하고 좋아요를 위임한다")
        void verifiesProfileAndDelegates() {
            feedLikeFacade.likeFeed(liker, feedId);

            verify(profileService).verifyMyProfileExists(liker);
            verify(feedLikeService).likeFeed(liker, feedId);
        }

        @Test
        @DisplayName("내 프로필이 없으면 PROFILE_NOT_FOUND 예외가 발생하고 저장하지 않는다")
        void profileNotFoundAndNotSaved() {
            willThrow(new FitsetClientErrorException(ClientErrorCode.PROFILE_NOT_FOUND))
                    .given(profileService)
                    .verifyMyProfileExists(liker);

            assertThatThrownBy(() -> feedLikeFacade.likeFeed(liker, feedId))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
            verifyNoInteractions(feedLikeService);
        }
    }

    @Nested
    @DisplayName("피드 좋아요를 취소할 때")
    class UnlikeFeed {

        @Test
        @DisplayName("좋아요 취소를 위임한다")
        void delegatesToService() {
            feedLikeFacade.unlikeFeed(liker, feedId);

            verify(feedLikeService).unlikeFeed(liker, feedId);
        }
    }
}
