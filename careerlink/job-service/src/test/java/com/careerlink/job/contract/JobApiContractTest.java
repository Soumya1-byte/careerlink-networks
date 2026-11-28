package com.careerlink.job.contract;

import com.careerlink.job.model.EmploymentType;
import com.careerlink.job.model.JobDocument;
import com.careerlink.job.model.JobStatus;
import com.careerlink.job.repository.JobRepository;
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
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class JobApiContractTest {
    private static final MongoServer SERVER = new MongoServer(new MemoryBackend());
    private static final InetSocketAddress ADDRESS = SERVER.bind();

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", () -> "mongodb://127.0.0.1:" + ADDRESS.getPort() + "/job_contract");
    }

    @AfterAll
    static void shutdown() {
        SERVER.shutdown();
    }

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JobRepository jobs;
    @Autowired
    private ObjectMapper mapper;

    @Test
    void getJobMatchesSharedContract() throws Exception {
        JsonNode contract = mapper.readTree(getClass().getResourceAsStream("/contracts/job-by-id.json"));
        JsonNode data = contract.path("response").path("data");
        jobs.save(JobDocument.builder()
                .id(data.path("id").asText())
                .recruiterId(data.path("recruiterId").asText())
                .companyName(data.path("companyName").asText())
                .title(data.path("title").asText())
                .description("Contract fixture job used by downstream clients")
                .location("Pune")
                .employmentType(EmploymentType.FULL_TIME)
                .experienceRequired(2)
                .salaryMin(500000)
                .salaryMax(900000)
                .skills(java.util.List.of("Java"))
                .category("Software")
                .status(JobStatus.valueOf(data.path("status").asText()))
                .applicationDeadline(LocalDate.parse(data.path("applicationDeadline").asText()))
                .build());

        mvc.perform(get(contract.path("path").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(data.path("id").asText()))
                .andExpect(jsonPath("$.data.recruiterId").value(data.path("recruiterId").asText()))
                .andExpect(jsonPath("$.data.status").value(data.path("status").asText()))
                .andExpect(jsonPath("$.data.applicationDeadline").value(data.path("applicationDeadline").asText()))
                .andExpect(jsonPath("$.data.title").value(data.path("title").asText()))
                .andExpect(jsonPath("$.data.companyName").value(data.path("companyName").asText()));
    }
}
