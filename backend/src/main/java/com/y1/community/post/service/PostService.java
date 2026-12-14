package com.y1.community.post.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.y1.community.post.dto.CreatePostRequest;
import com.y1.community.post.entity.Post;
import com.y1.community.post.mapper.PostMapper;
import com.y1.community.post.vo.PostDetailVO;
import com.y1.community.user.entity.User;
import com.y1.community.user.mapper.UserMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PostService {

    private static final int SUMMARY_LENGTH = 200;

    private final PostMapper postMapper;
    private final UserMapper userMapper;
    private final MarkdownService markdownService;

    public PostService(PostMapper postMapper, UserMapper userMapper, MarkdownService markdownService) {
        this.postMapper = postMapper;
        this.userMapper = userMapper;
        this.markdownService = markdownService;
    }

    @Transactional
    public PostDetailVO create(Long userId, CreatePostRequest req) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户不存在");
        }
        requireCanWrite(user);

        Post post = new Post();
        post.setUserId(userId);
        post.setTitle(req.title());
        post.setContentMd(req.contentMd());
        post.setContentHtml(markdownService.toHtml(req.contentMd()));   // 渲染时就防了 XSS
        post.setSummary(markdownService.toSummary(req.contentMd(), SUMMARY_LENGTH));
        post.setStatus(0);
        postMapper.insert(post);

        // 冗余计数 +1，与插入同一个事务
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .setSql("post_count = post_count + 1"));

        return PostDetailVO.from(postMapper.selectById(post.getId()), user.getNickname());
    }

    public PostDetailVO detail(Long id) {
        Post post = postMapper.selectById(id);
        if (post == null || !Integer.valueOf(0).equals(post.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "帖子不存在或已下架");
        }
        User author = userMapper.selectById(post.getUserId());
        return PostDetailVO.from(post, author == null ? "已注销用户" : author.getNickname());
    }

    /** 禁言（1）和封禁（2）都不允许写；封禁在登录时已拦住，这里主要挡禁言 */
    private void requireCanWrite(User user) {
        if (Integer.valueOf(2).equals(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号已被封禁");
        }
        if (Integer.valueOf(1).equals(user.getStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号已被禁言，无法发帖");
        }
    }
}