package com.careerlink.application.service;

import com.careerlink.application.client.JobClient;
import com.careerlink.application.dto.OfferRequest;
import com.careerlink.application.exception.UnauthorizedException;
import com.careerlink.application.repository.ApplicationRepository;
import com.careerlink.application.repository.OfferRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class OfferServiceTest {
    private final OfferService service = new OfferService(
            mock(OfferRepository.class),
            mock(ApplicationRepository.class),
            mock(JobClient.class),
            mock(NotificationService.class));

    @Test
    void candidateCannotCreateOffer() {
        OfferRequest request = new OfferRequest("a1", 120000d, "USD", null, "FULL_TIME", "Welcome");
        assertThatThrownBy(() -> service.createOffer("c1", "CANDIDATE", request))
                .isInstanceOf(UnauthorizedException.class);
    }
}
