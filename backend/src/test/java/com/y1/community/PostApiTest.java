package com.y1.community;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.y1.community.security.JwtService;
import com.y1.community.user.entity.User;
import com.y1.community.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class PostApiTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper om;

    @Autowired
    JwtService jwtService;

    @Autowired
    UserMapper userMapper;

    private String bearer(Long userId) {
        User user = userMapper.selectById(userId);
        return "Bearer " + jwtService.createAccessToken(user);
    }

    private JsonNode createPost(String title, String contentMd, List<String> tags) throws Exception {
        MvcResult result = mvc.perform(post("/api/posts")
                        .header("Authorization", bearer(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of(
                                "title", title,
                                "contentMd", contentMd,
                                "tagNames", tags))))
                .andExpect(status().isCreated())
                .andReturn();
        return om.readTree(result.getResponse().getContentAsString());
    }

    @Test
    void createEscapesHtmlAndBindsTags() throws Exception {
        JsonNode post = createPost("XSS 测试帖", "# 标题\n\n<script>alert(1)</script>", List.of("Java", "测试"));

        assertThat(post.path("id").asText()).isNotBlank();
        assertThat(post.path("contentHtml").asText())
                .contains("<h1>")
                .contains("&lt;script&gt;")
                .doesNotContain("<script>");
        assertThat(post.path("summary").asText()).doesNotContain("<");
        assertThat(post.path("tags").toString()).contains("Java").contains("测试");
    }

    @Test
    void listReturnsSummaryWithoutContent() throws Exception {
        createPost("列表测试", "列表测试正文 " + System.nanoTime(), List.of());

        mvc.perform(get("/api/posts")
                        .param("page", "1").param("size", "5")
                        .header("Authorization", bearer(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.records").isArray())
                .andExpect(jsonPath("$.records[0].title").exists())
                .andExpect(jsonPath("$.records[0].contentHtml").doesNotExist())
                .andExpect(jsonPath("$.records[0].contentMd").doesNotExist());
    }

    @Test
    void authorCanUpdateAndDelete() throws Exception {
        JsonNode post = createPost("待编辑", "待编辑的正文", List.of());
        String id = post.path("id").asText();

        mvc.perform(put("/api/posts/" + id)
                        .header("Authorization", bearer(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of(
                                "title", "改过的标题",
                                "contentMd", "**新正文**"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("改过的标题"))
                .andExpect(jsonPath("$.contentHtml").value("<p><strong>新正文</strong></p>\n"));

        mvc.perform(delete("/api/posts/" + id).header("Authorization", bearer(1L)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/posts/" + id).header("Authorization", bearer(1L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void otherUserCannotEdit() throws Exception {
        JsonNode post = createPost("别人的帖子", "正文", List.of());
        String id = post.path("id").asText();

        mvc.perform(put("/api/posts/" + id)
                        .header("Authorization", bearer(2L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of(
                                "title", "篡改",
                                "contentMd", "x"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void mutedUserCannotPost() throws Exception {
        User demo = userMapper.selectById(1L);
        demo.setStatus(1);
        userMapper.updateById(demo);
        try {
            mvc.perform(post("/api/posts")
                            .header("Authorization", bearer(1L))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"禁言测试\",\"contentMd\":\"正文\"}"))
                    .andExpect(status().isForbidden());
        } finally {
            demo.setStatus(0);
            userMapper.updateById(demo);
        }
    }
}
