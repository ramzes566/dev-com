package com.y1.community.post.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.y1.community.post.entity.Post;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PostMapper extends BaseMapper<Post> {
}