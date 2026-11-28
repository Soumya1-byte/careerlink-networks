package com.careerlink.job.contract;

import com.careerlink.job.client.ProfileClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProfileClientContractTest {
    private final ObjectMapper mapper = new ObjectMapper();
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
    void jobServiceReadsSkillsLocationAndExperienceFromProfileContract() throws Exception {
        JsonNode contract = mapper.readTree(getClass().getResourceAsStream("/contracts/candidate-profile.json"));
        server.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody(contract.path("response").toString()));

        ProfileClient client = new ProfileClient(server.url("/").toString());
        ProfileClient.CandidateData candidate = client.getCandidate(contract.path("response").path("data").path("userId").asText());

        assertThat(server.takeRequest().getPath()).isEqualTo(contract.path("path").asText());
        assertThat(candidate.skills()).containsExactly("Java", "Spring");
        assertThat(candidate.location()).isEqualTo("Pune");
        assertThat(candidate.experienceCount()).isEqualTo(1);
    }
}
