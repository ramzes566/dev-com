package com.y1.community.comment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.y1.community.comment.entity.Comment;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
}
