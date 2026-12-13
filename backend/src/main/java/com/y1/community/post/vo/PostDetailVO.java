package com.y1.community.post.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.y1.community.post.entity.Post;

import java.time.LocalDateTime;

public record PostDetailVO(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String title,
        String contentHtml,
        String summary,

        @JsonSerialize(using = ToStringSerializer.class) Long authorId,
        String authorName,

        Integer viewCount,
        Integer likeCount,
        Integer collectCount,
        Integer commentCount,
        LocalDateTime createdAt
) {
    public static PostDetailVO from(Post p, String authorName) {
        return new PostDetailVO(
                p.getId(),
                p.getTitle(),
                p.getContentHtml(),
                p.getSummary(),
                p.getUserId(),
                authorName,
                p.getViewCount(),
                p.getLikeCount(),
                p.getCollectCount(),
                p.getCommentCount(),
                p.getCreatedAt()
        );
    }
}