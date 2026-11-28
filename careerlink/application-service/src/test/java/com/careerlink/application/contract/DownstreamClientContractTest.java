package com.careerlink.application.contract;

import com.careerlink.application.client.CandidateProfileDto;
import com.careerlink.application.client.JobClient;
import com.careerlink.application.client.JobDto;
import com.careerlink.application.client.ProfileClient;
import com.careerlink.application.client.RemoteApiResponse;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import feign.Feign;
import feign.Response;
import feign.codec.Decoder;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.openfeign.support.SpringMvcContract;

import java.lang.reflect.Type;

import static org.assertj.core.api.Assertions.assertThat;

class DownstreamClientContractTest {
    private final ObjectMapper mapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private MockWebServer server;

    @BeforeEach
    void start() throws Exception {
        server = new MockWebServer();
        server.start();
    }

    @AfterEach
    void stop() throws Exception {
        server.shutdown();
    }

    @Test
    void applicationServiceReadsJobContract() throws Exception {
        JsonNode contract = mapper.readTree(getClass().getResourceAsStream("/contracts/job-by-id.json"));
        server.enqueue(json(contract.path("response")));

        JobClient client = feign(JobClient.class);
        RemoteApiResponse<JobDto> response = client.getJob("job-1");

        assertThat(server.takeRequest().getPath()).isEqualTo("/api/jobs/job-1");
        JobDto job = response.data();
        assertThat(job.id()).isEqualTo("job-1");
        assertThat(job.recruiterId()).isEqualTo("rec-1");
        assertThat(job.status()).isEqualTo("OPEN");
        assertThat(job.applicationDeadline()).hasToString("2026-12-31");
        assertThat(job.title()).isEqualTo("Backend Engineer");
        assertThat(job.companyName()).isEqualTo("CareerLink");
    }

    @Test
    void applicationServiceReadsProfileContract() throws Exception {
        JsonNode contract = mapper.readTree(getClass().getResourceAsStream("/contracts/candidate-profile.json"));
        server.enqueue(json(contract.path("response")));

        ProfileClient client = feign(ProfileClient.class);
        RemoteApiResponse<CandidateProfileDto> response = client.getCandidate("c1", "CANDIDATE", "c1");

        assertThat(server.takeRequest().getPath()).isEqualTo("/api/profiles/candidate/c1");
        assertThat(response.data().userId()).isEqualTo("c1");
        assertThat(response.data().resumeUrl()).isEqualTo("https://files.example/resume.pdf");
    }

    private MockResponse json(JsonNode body) {
        return new MockResponse().setHeader("Content-Type", "application/json").setBody(body.toString());
    }

    private <T> T feign(Class<T> type) {
        Decoder decoder = (Response response, Type target) -> {
            if (response.body() == null) {
                return null;
            }
            try (var in = response.body().asInputStream()) {
                return mapper.readValue(in, mapper.constructType(target));
            }
        };
        return Feign.builder()
                .contract(new SpringMvcContract())
                .decoder(decoder)
                .target(type, server.url("/").toString());
    }
}
