package com.careerlink.profile.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ProfileIntegrationTest {

    @Container
    static MongoDBContainer mongo = new MongoDBContainer("mongo:6.0");

    @DynamicPropertySource
    static void mongoProps(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongo::getReplicaSetUrl);
    }

    @Autowired MockMvc mvc;
    @Autowired MongoTemplate mongoTemplate;

    @BeforeEach
    void clean() {
        mongoTemplate.getDb().drop();
    }

    @Test
    void candidateCanCreateAndRetrieveProfile() throws Exception {
        String body = "{\"fullName\":\"Rahul Sharma\",\"email\":\"rahul@example.com\",\"phone\":\"9999999999\"," +
                "\"location\":\"Pune\",\"headline\":\"Java Dev\",\"summary\":\"Experienced developer\"," +
                "\"skills\":[\"Java\",\"Spring\"],\"education\":[],\"experience\":[],\"resumeUrl\":null}";

        mvc.perform(post("/api/profiles/candidate")
                .header("X-User-Id", "u1")
                .header("X-User-Role", "CANDIDATE")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Rahul Sharma"))
                .andExpect(jsonPath("$.data.userId").value("u1"));

        mvc.perform(get("/api/profiles/candidate/u1")
                .header("X-User-Id", "u1")
                .header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("rahul@example.com"));
    }

    @Test
    void candidateCannotAccessAnotherCandidateProfile() throws Exception {
        String body = "{\"fullName\":\"Rahul\",\"email\":\"rahul@example.com\",\"phone\":null," +
                "\"location\":null,\"headline\":\"Dev\",\"summary\":\"Dev\"," +
                "\"skills\":[\"Java\"],\"education\":[],\"experience\":[],\"resumeUrl\":null}";

        mvc.perform(post("/api/profiles/candidate")
                .header("X-User-Id", "u1")
                .header("X-User-Role", "CANDIDATE")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isOk());

        mvc.perform(get("/api/profiles/candidate/u1")
                .header("X-User-Id", "u2")
                .header("X-User-Role", "CANDIDATE"))
                .andExpect(status().isForbidden());
    }

    @Test
    void recruiterCanCreateAndRetrieveProfile() throws Exception {
        String body = "{\"companyName\":\"Acme Corp\",\"companyDescription\":\"Tech company\"," +
                "\"website\":\"https://acme.com\",\"industry\":\"Technology\",\"location\":\"Mumbai\"}";

        mvc.perform(post("/api/profiles/recruiter")
                .header("X-User-Id", "r1")
                .header("X-User-Role", "RECRUITER")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.companyName").value("Acme Corp"));

        mvc.perform(get("/api/profiles/recruiter/r1")
                .header("X-User-Id", "r1")
                .header("X-User-Role", "RECRUITER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.industry").value("Technology"));
    }
}
