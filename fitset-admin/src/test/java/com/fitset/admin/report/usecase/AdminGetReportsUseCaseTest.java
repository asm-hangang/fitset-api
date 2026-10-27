package com.fitset.admin.report.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.fitset.admin.fixture.report.ReportFixture;
import com.fitset.admin.report.usecase.output.ReportOutput;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AdminGetReportsUseCaseTest {

    @Mock ReportRepository reportRepository;
    @Mock UserProfileRepository userProfileRepository;
    @InjectMocks AdminGetReportsUseCase adminGetReportsUseCase;

    private final UUID reporter = UUID.randomUUID();
    private final UUID targetUser = UUID.randomUUID();

    private Report 신고() {
        Report report = ReportFixture.report(reporter, ReportTargetType.FEED, UUID.randomUUID(), targetUser);
        ReflectionTestUtils.setField(report, "id", UUID.randomUUID());

        return report;
    }

    private void 신고가_있다(ReportStatus status, List<Report> reports, boolean hasNext) {
        given(reportRepository.findPageByStatus(eq(status), any()))
                .willReturn(new SliceImpl<>(reports, PageRequest.of(0, 20), hasNext));
    }

    private AdminGetReportsUseCase.Output 조회(ReportStatus status) {
        return adminGetReportsUseCase.execute(new AdminGetReportsUseCase.Input(status, 0, 20));
    }

    @Nested
    class 관리자는_신고_목록을_상태별로_볼_수_있다 {

        @Test
        void 신고가_없으면_빈_목록이다() {
            신고가_있다(ReportStatus.RESOLVED, List.of(), false);

            AdminGetReportsUseCase.Output output = 조회(ReportStatus.RESOLVED);

            assertThat(output.items()).isEmpty();
            assertThat(output.hasNext()).isFalse();
        }

        @Test
        void 신고마다_신고자_닉네임이_붙고_다음_페이지_여부를_전달한다() {
            Report report = 신고();
            신고가_있다(ReportStatus.RECEIVED, List.of(report), true);
            given(userProfileRepository.findAllByUserIdIn(List.of(reporter)))
                    .willReturn(List.of(UserProfileFixture.profile(reporter, "신고자")));

            AdminGetReportsUseCase.Output output = 조회(ReportStatus.RECEIVED);

            ReportOutput item = output.items().getFirst();
            assertThat(item.id()).isEqualTo(report.getId());
            assertThat(item.reporterId()).isEqualTo(reporter);
            assertThat(item.reporterNickname()).isEqualTo("신고자");
            assertThat(item.targetType()).isEqualTo(ReportTargetType.FEED);
            assertThat(item.targetUserId()).isEqualTo(targetUser);
            assertThat(item.targetNickname()).isEqualTo(report.getTargetNickname());
            assertThat(item.status()).isEqualTo(ReportStatus.RECEIVED);
            assertThat(output.hasNext()).isTrue();
        }

        @Test
        void 신고자_프로필이_없으면_닉네임은_비어_있다() {
            Report report = 신고();
            신고가_있다(null, List.of(report), false);
            given(userProfileRepository.findAllByUserIdIn(List.of(reporter))).willReturn(List.of());

            AdminGetReportsUseCase.Output output = 조회(null);

            assertThat(output.items().getFirst().reporterNickname()).isNull();
        }
    }
}
