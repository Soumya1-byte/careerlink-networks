package com.careerlink.application.service;

import com.careerlink.application.client.JobClient;
import com.careerlink.application.dto.InterviewRequest;
import com.careerlink.application.exception.UnauthorizedException;
import com.careerlink.application.repository.ApplicationRepository;
import com.careerlink.application.repository.InterviewRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class InterviewServiceTest {
    private final InterviewService service = new InterviewService(
            mock(InterviewRepository.class),
            mock(ApplicationRepository.class),
            mock(JobClient.class),
            mock(NotificationService.class));

    @Test
    void candidateCannotScheduleInterview() {
        InterviewRequest request = new InterviewRequest(
                "a1", "TECHNICAL", Instant.parse("2026-12-01T10:00:00Z"), 45, "REMOTE", "https://meet.example", null, null);
        assertThatThrownBy(() -> service.scheduleInterview("c1", "CANDIDATE", request))
                .isInstanceOf(UnauthorizedException.class);
    }
}
