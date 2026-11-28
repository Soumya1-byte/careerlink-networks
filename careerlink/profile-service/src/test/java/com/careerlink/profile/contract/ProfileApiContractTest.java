package com.careerlink.profile.contract;

import com.careerlink.profile.model.CandidateProfile;
import com.careerlink.profile.repository.CandidateProfileRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.util.ArrayList;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class ProfileApiContractTest {
    private static final MongoServer SERVER = new MongoServer(new MemoryBackend());
    private static final InetSocketAddress ADDRESS = SERVER.bind();

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> "mongodb://127.0.0.1:" + ADDRESS.getPort() + "/profile_contract");
    }

    @AfterAll
    static void shutdown() {
        SERVER.shutdown();
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private CandidateProfileRepository profiles;
    @Autowired
    private ObjectMapper mapper;

    @Test
    void getCandidateMatchesSharedContract() throws Exception {
        JsonNode contract = mapper.readTree(getClass().getResourceAsStream("/contracts/candidate-profile.json"));
        JsonNode data = contract.path("response").path("data");
        profiles.save(CandidateProfile.builder()
                .userId(data.path("userId").asText())
                .fullName(data.path("fullName").asText())
                .email(data.path("email").asText())
                .location(data.path("location").asText())
                .skills(strings(data.path("skills")))
                .experience(strings(data.path("experience")))
                .resumeUrl(data.path("resumeUrl").asText())
                .build());

        mvc.perform(get(contract.path("path").asText())
                        .header("X-User-Id", contract.path("headers").path("X-User-Id").asText())
                        .header("X-User-Role", contract.path("headers").path("X-User-Role").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.userId").value(data.path("userId").asText()))
                .andExpect(jsonPath("$.data.location").value(data.path("location").asText()))
                .andExpect(jsonPath("$.data.skills[0]").value(data.path("skills").get(0).asText()))
                .andExpect(jsonPath("$.data.experience[0]").value(data.path("experience").get(0).asText()))
                .andExpect(jsonPath("$.data.resumeUrl").value(data.path("resumeUrl").asText()));
    }

    private static List<String> strings(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(node -> values.add(node.asText()));
        return values;
    }
}
