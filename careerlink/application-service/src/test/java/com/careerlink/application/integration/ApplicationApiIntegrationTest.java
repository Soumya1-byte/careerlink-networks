package com.careerlink.application.integration;

import com.careerlink.application.client.JobClient;
import com.careerlink.application.client.JobDto;
import com.careerlink.application.client.ProfileClient;
import com.careerlink.application.client.RemoteApiResponse;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.net.InetSocketAddress;
import java.time.LocalDate;

import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "eureka.client.enabled=false",
        "eureka.client.register-with-eureka=false",
        "eureka.client.fetch-registry=false",
        "spring.cloud.discovery.enabled=false",
        "spring.cloud.openfeign.client.config.job-service.url=http://127.0.0.1:9",
        "spring.cloud.openfeign.client.config.profile-service.url=http://127.0.0.1:9"
})
class ApplicationApiIntegrationTest {
    private static final MongoServer SERVER = new MongoServer(new MemoryBackend());
    private static final InetSocketAddress ADDRESS = SERVER.bind();

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> "mongodb://127.0.0.1:" + ADDRESS.getPort() + "/application_it");
    }

    @AfterAll
    static void shutdown() {
        SERVER.shutdown();
    }

    @Autowired
    private MockMvc mvc;

    @MockBean
    private JobClient jobClient;

    @MockBean
    private ProfileClient profileClient;

    @Test
    void candidateAppliesOnceAndListsOwnApplication() throws Exception {
        when(jobClient.getJob("job-it")).thenReturn(new RemoteApiResponse<>(true, "ok",
                new JobDto("job-it", "rec-it", "OPEN", LocalDate.now().plusDays(10), "Backend Engineer", "CareerLink")));

        String body = """
                {"jobId":"job-it","resumeUrl":"resume.pdf","coverLetter":"Interested"}
                """;
        mvc.perform(post("/api/applications")
                        .header("X-User-Id", "c-it")
                        .header("X-User-Role", "CANDIDATE")
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPLIED"))
                .andExpect(jsonPath("$.data.candidateId").value("c-it"));

        mvc.perform(get("/api/applications/candidate/c-it")
                        .header("X-User-Id", "c-it")
                        .header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].jobId").value("job-it"));

        mvc.perform(post("/api/applications")
                        .header("X-User-Id", "c-it")
                        .header("X-User-Role", "CANDIDATE")
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict());
    }
}
