package com.careerlink.job.integration;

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
import org.springframework.test.web.servlet.MvcResult;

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
        "spring.cloud.discovery.enabled=false",
        "profile.service.url=http://127.0.0.1:9"
})
class JobApiIntegrationTest {
    private static final MongoServer SERVER = new MongoServer(new MemoryBackend());
    private static final InetSocketAddress ADDRESS = SERVER.bind();

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> "mongodb://127.0.0.1:" + ADDRESS.getPort() + "/job_it");
    }

    @AfterAll
    static void shutdown() {
        SERVER.shutdown();
    }

    @Autowired
    private MockMvc mvc;

    @Test
    void recruiterCreatesJobAndCanReadItBack() throws Exception {
        MvcResult created = mvc.perform(post("/api/jobs")
                        .header("X-User-Id", "rec-it")
                        .header("X-User-Role", "RECRUITER")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {
                                  "title":"Java Backend Developer",
                                  "description":"Looking for an experienced Spring Boot developer",
                                  "location":"Pune",
                                  "employmentType":"FULL_TIME",
                                  "experienceRequired":2,
                                  "salaryMin":500000,
                                  "salaryMax":900000,
                                  "skills":["Java","Spring Boot"],
                                  "category":"Software",
                                  "status":"OPEN",
                                  "applicationDeadline":"2026-12-31",
                                  "companyName":"CareerLink"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recruiterId").value("rec-it"))
                .andExpect(jsonPath("$.data.status").value("OPEN"))
                .andReturn();

        String body = created.getResponse().getContentAsString();
        String jobId = com.jayway.jsonpath.JsonPath.read(body, "$.data.id");

        mvc.perform(get("/api/jobs/" + jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Java Backend Developer"))
                .andExpect(jsonPath("$.data.companyName").value("CareerLink"));

        mvc.perform(get("/api/jobs/recruiter/rec-it")
                        .header("X-User-Id", "rec-it")
                        .header("X-User-Role", "RECRUITER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(jobId));
    }
}
