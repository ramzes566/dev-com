package com.y1.community.post.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 列表页视图：只有摘要，没有 contentMd / contentHtml。
 */
public record PostSummaryVO(
        @JsonSerialize(using = ToStringSerializer.class) Long id,
        String title,
        String summary,

        @JsonSerialize(using = ToStringSerializer.class) Long authorId,
        String authorName,
        List<String> tags,

        Integer viewCount,
        Integer likeCount,
        Integer collectCount,
        Integer commentCount,
        LocalDateTime createdAt
) {
}
