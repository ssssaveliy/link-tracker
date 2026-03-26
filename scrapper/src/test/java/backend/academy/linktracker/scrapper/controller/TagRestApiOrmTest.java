package backend.academy.linktracker.scrapper.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import backend.academy.linktracker.scrapper.dto.TagListResponse;
import backend.academy.linktracker.scrapper.dto.TagRenameRequest;
import backend.academy.linktracker.scrapper.dto.TagRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "scrapper.storage.access-type=ORM")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class TagRestApiOrmTest {

    @Autowired
    MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute(
                "TRUNCATE TABLE subscription_filters, subscription_tags, subscriptions, tags, links, chats RESTART IDENTITY CASCADE");
    }

    @Test
    void tagCrudScenario_orm() throws Exception {
        mockMvc.perform(post("/tags")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TagRequest("backend"))))
                .andExpect(status().isOk());

        mockMvc.perform(put("/tags/backend")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TagRenameRequest("spring"))))
                .andExpect(status().isOk());

        var response = mockMvc.perform(get("/tags").param("limit", "10").param("offset", "0"))
                .andExpect(status().isOk())
                .andReturn();

        TagListResponse listResponse =
                objectMapper.readValue(response.getResponse().getContentAsString(), TagListResponse.class);
        assertThat(listResponse.getTags()).containsExactly("spring");

        mockMvc.perform(delete("/tags/spring")).andExpect(status().isOk());
    }
}
