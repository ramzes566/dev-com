package com.y1.community.post.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdatePostRequest(

        @NotBlank(message = "标题不能为空")
        @Size(max = 120, message = "标题最长 120 字")
        String title,

        @NotBlank(message = "正文不能为空")
        @Size(max = 20000, message = "正文最长 20000 字")
        String contentMd,

        /** 传 null 表示不改标签；传空列表表示清空标签 */
        @Size(max = 5, message = "最多 5 个标签")
        List<@Size(max = 30, message = "单个标签最长 30 字") String> tagNames
) {
}
