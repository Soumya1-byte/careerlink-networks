package com.careerlink.profile.integration;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.net.InetSocketAddress;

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
        "spring.cloud.discovery.enabled=false"
})
class ProfileApiIntegrationTest {
    private static final MongoServer SERVER = new MongoServer(new MemoryBackend());
    private static final InetSocketAddress ADDRESS = SERVER.bind();

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> "mongodb://127.0.0.1:" + ADDRESS.getPort() + "/profile_it");
    }

    @AfterAll
    static void shutdown() {
        SERVER.shutdown();
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void candidateSavesProfileAndReadsItBack() throws Exception {
        mvc.perform(post("/api/profiles/candidate")
                        .header("X-User-Id", "c-it")
                        .header("X-User-Role", "CANDIDATE")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"fullName":"Ada Lovelace","email":"ada.it@example.com","location":"Pune","skills":["Java"],"resumeUrl":"resume.pdf"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value("c-it"));

        mvc.perform(get("/api/profiles/candidate/c-it")
                        .header("X-User-Id", "c-it")
                        .header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("ada.it@example.com"))
                .andExpect(jsonPath("$.data.resumeUrl").value("resume.pdf"));
    }
}
