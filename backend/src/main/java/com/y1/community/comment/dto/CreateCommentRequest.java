package com.y1.community.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(

        @NotBlank(message = "评论内容不能为空")
        @Size(max = 1000, message = "评论最长 1000 字")
        String content,

        /** 为空表示发一级评论；非空表示回复该评论 */
        Long parentId
) {
}
