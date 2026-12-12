package com.fitset.core.report.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("신고 상태")
class ReportStatusTest {

    @Nested
    @DisplayName("신고 대상을 지울지 판단할 때")
    class RemovesTarget {

        @Test
        @DisplayName("해결로 처리하면 대상을 지운다")
        void removesWhenResolved() {
            assertThat(ReportStatus.RESOLVED.removesTarget()).isTrue();
        }

        @Test
        @DisplayName("기각하거나 접수 상태면 대상을 지우지 않는다")
        void keepsWhenDismissedOrReceived() {
            assertThat(ReportStatus.DISMISSED.removesTarget()).isFalse();
            assertThat(ReportStatus.RECEIVED.removesTarget()).isFalse();
        }
    }
}
