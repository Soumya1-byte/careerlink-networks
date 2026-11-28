package com.careerlink.application.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationStatusTest {
    @Test
    void recruiterPipelineAllowsForwardMovesOnly() {
        assertThat(ApplicationStatus.APPLIED.canTransitionTo(ApplicationStatus.UNDER_REVIEW)).isTrue();
        assertThat(ApplicationStatus.UNDER_REVIEW.canTransitionTo(ApplicationStatus.INTERVIEW_SCHEDULED)).isTrue();
        assertThat(ApplicationStatus.OFFERED.canTransitionTo(ApplicationStatus.HIRED)).isTrue();
        assertThat(ApplicationStatus.HIRED.canTransitionTo(ApplicationStatus.REJECTED)).isFalse();
        assertThat(ApplicationStatus.REJECTED.canTransitionTo(ApplicationStatus.APPLIED)).isFalse();
    }

    @Test
    void withdrawnIsCandidateOnly() {
        assertThat(ApplicationStatus.isCandidateOnlyStatus(ApplicationStatus.WITHDRAWN)).isTrue();
        assertThat(ApplicationStatus.isCandidateOnlyStatus(ApplicationStatus.REJECTED)).isFalse();
    }
}
