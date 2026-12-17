package com.y1.community.post.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.y1.community.common.PageVO;
import com.y1.community.post.dto.CreatePostRequest;
import com.y1.community.post.dto.UpdatePostRequest;
import com.y1.community.post.entity.Post;
import com.y1.community.post.mapper.PostMapper;
import com.y1.community.post.vo.PostDetailVO;
import com.y1.community.post.vo.PostSummaryVO;
import com.y1.community.tag.service.TagService;
import com.y1.community.user.entity.User;
import com.y1.community.user.mapper.UserMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class PostService {

    private static final int SUMMARY_LENGTH = 200;
    private static final int MAX_PAGE_SIZE = 100;

    private final PostMapper postMapper;
    private final UserMapper userMapper;
    private final MarkdownService markdownService;
    private final TagService tagService;

    public PostService(PostMapper postMapper,
                       UserMapper userMapper,
                       MarkdownService markdownService,
                       TagService tagService) {
        this.postMapper = postMapper;
        this.userMapper = userMapper;
        this.markdownService = markdownService;
        this.tagService = tagService;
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

        tagService.bind(post.getId(), req.tagNames());

        // 冗余计数 +1，与插入同一个事务
        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .setSql("post_count = post_count + 1"));

        return detail(post.getId());
    }

    /** 列表页：只查摘要列，绝不把 content_md / content_html 拉进内存 */
    public PageVO<PostSummaryVO> list(int page, int size, Long tagId) {
        long current = Math.max(page, 1);
        long pageSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Post> query = Wrappers.<Post>lambdaQuery()
                .select(Post::getId, Post::getUserId, Post::getTitle, Post::getSummary,
                        Post::getViewCount, Post::getLikeCount, Post::getCollectCount,
                        Post::getCommentCount, Post::getCreatedAt)
                .eq(Post::getStatus, 0)
                .orderByDesc(Post::getCreatedAt)
                .orderByDesc(Post::getId);

        if (tagId != null) {
            query.inSql(Post::getId, "SELECT post_id FROM post_tag WHERE tag_id = " + tagId);
        }

        Page<Post> result = postMapper.selectPage(new Page<>(current, pageSize), query);
        return new PageVO<>(toSummaries(result.getRecords()), result.getTotal(), current, pageSize);
    }

    public PostDetailVO detail(Long id) {
        Post post = postMapper.selectById(id);
        if (post == null || !Integer.valueOf(0).equals(post.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "帖子不存在或已下架");
        }
        User author = userMapper.selectById(post.getUserId());
        return PostDetailVO.from(post,
                author == null ? "已注销用户" : author.getNickname(),
                tagService.namesOf(post.getId()));
    }

    @Transactional
    public PostDetailVO update(Long userId, Long postId, UpdatePostRequest req) {
        Post post = requireOwned(userId, postId);
        requireCanWrite(userMapper.selectById(userId));

        post.setTitle(req.title());
        post.setContentMd(req.contentMd());
        post.setContentHtml(markdownService.toHtml(req.contentMd()));
        post.setSummary(markdownService.toSummary(req.contentMd(), SUMMARY_LENGTH));
        postMapper.updateById(post);

        // tagNames == null 表示不改标签；空列表表示清空
        if (req.tagNames() != null) {
            tagService.unbind(postId);
            tagService.bind(postId, req.tagNames());
        }
        return detail(postId);
    }

    @Transactional
    public void delete(Long userId, Long postId) {
        requireOwned(userId, postId);

        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .eq(Post::getId, postId)
                .set(Post::getStatus, 1));

        tagService.unbind(postId);

        userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .setSql("post_count = GREATEST(post_count - 1, 0)"));
    }

    private Post requireOwned(Long userId, Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null || !Integer.valueOf(0).equals(post.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "帖子不存在或已下架");
        }
        if (!post.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只能操作自己的帖子");
        }
        return post;
    }

    private List<PostSummaryVO> toSummaries(List<Post> posts) {
        if (posts.isEmpty()) {
            return List.of();
        }
        List<Long> userIds = posts.stream().map(Post::getUserId).distinct().toList();
        Map<Long, String> nicknames = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getNickname));
        Map<Long, List<String>> tags = tagService.namesByPostIds(
                posts.stream().map(Post::getId).toList());

        return posts.stream().map(p -> new PostSummaryVO(
                p.getId(),
                p.getTitle(),
                p.getSummary(),
                p.getUserId(),
                nicknames.getOrDefault(p.getUserId(), "已注销用户"),
                tags.getOrDefault(p.getId(), List.of()),
                p.getViewCount(),
                p.getLikeCount(),
                p.getCollectCount(),
                p.getCommentCount(),
                p.getCreatedAt()
        )).toList();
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
