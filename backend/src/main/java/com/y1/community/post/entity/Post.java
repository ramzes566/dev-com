package com.y1.community.post.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("post")
public class Post {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;
    private String title;

    /** 纯文本摘要，列表页只读这一列 */
    private String summary;

    /** Markdown 原文，编辑时用 */
    private String contentMd;

    /** 服务端渲染结果，详情页直接用 */
    private String contentHtml;

    /** 0 正常 / 1 已下架 / 2 审核中 */
    private Integer status;

    private Integer viewCount;
    private Integer likeCount;
    private Integer collectCount;
    private Integer commentCount;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}