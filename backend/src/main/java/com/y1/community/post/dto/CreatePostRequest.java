package com.y1.community.post.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePostRequest(

        @NotBlank(message = "标题不能为空")
        @Size(max = 120, message = "标题最长 120 字")
        String title,

        @NotBlank(message = "正文不能为空")
        @Size(max = 20000, message = "正文最长 20000 字")
        String contentMd
) {
}