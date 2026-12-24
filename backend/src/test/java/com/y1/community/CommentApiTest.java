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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class CommentApiTest {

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

    private JsonNode createComment(long postId, long userId, String content, String parentId) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("content", content);
        if (parentId != null) {
            body.put("parentId", parentId);
        }
        MvcResult result = mvc.perform(post("/api/posts/" + postId + "/comments")
                        .header("Authorization", bearer(userId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return om.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode getComments(long postId) throws Exception {
        MvcResult result = mvc.perform(get("/api/posts/" + postId + "/comments")
                        .header("Authorization", bearer(1L)))
                .andExpect(status().isOk())
                .andReturn();
        return om.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode findById(JsonNode array, String id) {
        for (JsonNode node : array) {
            if (id.equals(node.path("id").asText())) {
                return node;
            }
        }
        return null;
    }

    @Test
    void listReturnsNestedCommentsFromSeed() throws Exception {
        mvc.perform(get("/api/posts/1001/comments").header("Authorization", bearer(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("2001"))
                .andExpect(jsonPath("$[0].authorName").value("爱丽丝"))
                .andExpect(jsonPath("$[0].rootId").doesNotExist())
                .andExpect(jsonPath("$[0].replies.length()").value(1))
                .andExpect(jsonPath("$[0].replies[0].id").value("2003"))
                .andExpect(jsonPath("$[0].replies[0].authorId").value("1"))
                .andExpect(jsonPath("$[0].replies[0].authorName").value("演示用户"))
                .andExpect(jsonPath("$[0].replies[0].rootId").value("2001"))
                .andExpect(jsonPath("$[0].replies[0].parentId").value("2001"))
                .andExpect(jsonPath("$[0].replies[0].replyToUserId").value("2"))
                .andExpect(jsonPath("$[0].replies[0].replyToUserName").value("爱丽丝"))
                .andExpect(jsonPath("$[0].replies[0].replies.length()").value(0))
                .andExpect(jsonPath("$[1].id").value("2002"))
                .andExpect(jsonPath("$[1].replies.length()").value(0));
    }

    @Test
    void createRootCommentIncrementsCommentCount() throws Exception {
        JsonNode created = createComment(1003L, 1L, "一级评论测试", null);

        assertThat(created.path("id").asText()).isNotBlank();
        assertThat(created.path("authorName").asText()).isEqualTo("演示用户");
        assertThat(created.path("rootId").isNull()).isTrue();
        assertThat(created.path("parentId").isNull()).isTrue();
        assertThat(created.path("replies").size()).isZero();

        JsonNode list = getComments(1003L);
        assertThat(list.size()).isEqualTo(3);
        assertThat(list.get(2).path("content").asText()).isEqualTo("一级评论测试");

        mvc.perform(get("/api/posts/1003").header("Authorization", bearer(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commentCount").value(3));
    }

    @Test
    void replyToRootAndReplyToReplyStayUnderSameRoot() throws Exception {
        JsonNode reply1 = createComment(1002L, 3L, "回复一级", "2004");
        assertThat(reply1.path("rootId").asText()).isEqualTo("2004");
        assertThat(reply1.path("parentId").asText()).isEqualTo("2004");
        assertThat(reply1.path("replyToUserId").asText()).isEqualTo("1");
        assertThat(reply1.path("replyToUserName").asText()).isEqualTo("演示用户");
        assertThat(reply1.path("replies").size()).isZero();

        String reply1Id = reply1.path("id").asText();
        JsonNode reply2 = createComment(1002L, 1L, "回复二级", reply1Id);
        assertThat(reply2.path("rootId").asText()).isEqualTo("2004");
        assertThat(reply2.path("parentId").asText()).isEqualTo(reply1Id);
        assertThat(reply2.path("replyToUserId").asText()).isEqualTo("3");
        assertThat(reply2.path("replyToUserName").asText()).isEqualTo("大V");

        JsonNode list = getComments(1002L);
        assertThat(list.size()).isEqualTo(2);
        JsonNode root2004 = findById(list, "2004");
        assertThat(root2004).isNotNull();

        JsonNode replies = root2004.path("replies");
        assertThat(replies.size()).isEqualTo(3);
        List<String> replyIds = replies.findValuesAsText("id");
        assertThat(replyIds).containsExactly("2006", reply1Id, reply2.path("id").asText());
        replies.forEach(r -> assertThat(r.path("replies").size()).isZero());
    }

    @Test
    void replyToCommentOfAnotherPostIsRejected() throws Exception {
        mvc.perform(post("/api/posts/1003/comments")
                        .header("Authorization", bearer(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"跨帖回复\",\"parentId\":\"2001\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void mutedUserCannotComment() throws Exception {
        User demo = userMapper.selectById(1L);
        demo.setStatus(1);
        userMapper.updateById(demo);
        try {
            mvc.perform(post("/api/posts/1001/comments")
                            .header("Authorization", bearer(1L))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"content\":\"禁言评论\"}"))
                    .andExpect(status().isForbidden());
        } finally {
            demo.setStatus(0);
            userMapper.updateById(demo);
        }
    }

    @Test
    void missingPostIs404AndBlankContentIs400() throws Exception {
        mvc.perform(post("/api/posts/999999/comments")
                        .header("Authorization", bearer(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"x\"}"))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/posts/999999/comments").header("Authorization", bearer(1L)))
                .andExpect(status().isNotFound());

        mvc.perform(post("/api/posts/1001/comments")
                        .header("Authorization", bearer(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }
}
