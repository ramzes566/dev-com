package com.y1.community.comment.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("comment")
public class Comment {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long postId;
    private Long userId;

    /** 一级评论为 null；二级评论指向所属一级评论 id */
    private Long rootId;

    /** 直接回复的那条评论 id；一级评论为 null */
    private Long parentId;

    /** 被回复人 id，渲染时省一次 join */
    private Long replyToUserId;

    private String content;
    private Integer likeCount;

    /** 0 正常 / 1 已删除 */
    private Integer status;

    private LocalDateTime createdAt;
}
