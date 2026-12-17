package com.y1.community.tag.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 帖子-标签关联，主键是联合主键 (post_id, tag_id)，没有单独 id */
@Data
@TableName("post_tag")
public class PostTag {

    private Long postId;
    private Long tagId;
    private LocalDateTime createdAt;
}
