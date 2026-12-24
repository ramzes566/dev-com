package com.y1.community.comment.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 评论视图：一级评论的 replies 挂二级回复；二级回复的 replies 恒为空列表。
 */
public record CommentVO(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String content,

        @JsonSerialize(using = ToStringSerializer.class) Long authorId,
        String authorName,

        /** 一级评论为 null；二级回复指向所属一级评论 */
        @JsonSerialize(using = ToStringSerializer.class) Long rootId,
        /** 直接回复的评论 id；一级评论为 null */
        @JsonSerialize(using = ToStringSerializer.class) Long parentId,

        @JsonSerialize(using = ToStringSerializer.class) Long replyToUserId,
        String replyToUserName,

        Integer likeCount,
        LocalDateTime createdAt,
        List<CommentVO> replies
) {
}
