package com.y1.community.comment.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.y1.community.comment.dto.CreateCommentRequest;
import com.y1.community.comment.entity.Comment;
import com.y1.community.comment.mapper.CommentMapper;
import com.y1.community.comment.vo.CommentVO;
import com.y1.community.post.entity.Post;
import com.y1.community.post.mapper.PostMapper;
import com.y1.community.user.entity.User;
import com.y1.community.user.mapper.UserMapper;
import com.y1.community.user.service.UserWriteGuard;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CommentService {

    private static final String DELETED_USER = "已注销用户";

    private final CommentMapper commentMapper;
    private final PostMapper postMapper;
    private final UserMapper userMapper;
    private final UserWriteGuard userWriteGuard;

    public CommentService(CommentMapper commentMapper,
                          PostMapper postMapper,
                          UserMapper userMapper,
                          UserWriteGuard userWriteGuard) {
        this.commentMapper = commentMapper;
        this.postMapper = postMapper;
        this.userMapper = userMapper;
        this.userWriteGuard = userWriteGuard;
    }

    /**
     * 详情页评论树：一级评论一条 SQL、全部二级回复一条 SQL，再批量查一次用户，固定三次查询，无 N+1。
     */
    public List<CommentVO> listByPost(Long postId) {
        requirePost(postId);

        List<Comment> roots = commentMapper.selectList(Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getPostId, postId)
                .isNull(Comment::getRootId)
                .eq(Comment::getStatus, 0)
                .orderByAsc(Comment::getCreatedAt)
                .orderByAsc(Comment::getId));
        if (roots.isEmpty()) {
            return List.of();
        }

        List<Comment> replies = commentMapper.selectList(Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getPostId, postId)
                .isNotNull(Comment::getRootId)
                .eq(Comment::getStatus, 0)
                .orderByAsc(Comment::getCreatedAt)
                .orderByAsc(Comment::getId));

        Set<Long> userIds = new HashSet<>();
        for (Comment c : roots) {
            userIds.add(c.getUserId());
        }
        for (Comment c : replies) {
            userIds.add(c.getUserId());
            if (c.getReplyToUserId() != null) {
                userIds.add(c.getReplyToUserId());
            }
        }
        Map<Long, String> nicknames = nicknamesOf(userIds);

        Map<Long, List<Comment>> repliesByRoot = replies.stream()
                .collect(Collectors.groupingBy(Comment::getRootId));

        return roots.stream()
                .map(root -> toVO(root, repliesByRoot.getOrDefault(root.getId(), List.of()), nicknames))
                .toList();
    }

    @Transactional
    public CommentVO create(Long userId, Long postId, CreateCommentRequest req) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户不存在");
        }
        userWriteGuard.requireCanWrite(user);
        requirePost(postId);

        Long rootId = null;
        Long replyToUserId = null;
        if (req.parentId() != null) {
            Comment parent = commentMapper.selectById(req.parentId());
            if (parent == null
                    || !Integer.valueOf(0).equals(parent.getStatus())
                    || !postId.equals(parent.getPostId())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "要回复的评论不存在");
            }
            // 只保留一层嵌套：回复二级评论时仍挂回同一个一级评论
            rootId = parent.getRootId() == null ? parent.getId() : parent.getRootId();
            replyToUserId = parent.getUserId();
        }

        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setRootId(rootId);
        comment.setParentId(req.parentId());
        comment.setReplyToUserId(replyToUserId);
        comment.setContent(req.content());
        comment.setLikeCount(0);
        comment.setStatus(0);
        commentMapper.insert(comment);

        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .eq(Post::getId, postId)
                .setSql("comment_count = comment_count + 1"));

        Comment saved = commentMapper.selectById(comment.getId());
        Set<Long> userIds = new HashSet<>();
        userIds.add(saved.getUserId());
        if (saved.getReplyToUserId() != null) {
            userIds.add(saved.getReplyToUserId());
        }
        return toVO(saved, List.of(), nicknamesOf(userIds));
    }

    private Post requirePost(Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null || !Integer.valueOf(0).equals(post.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "帖子不存在或已下架");
        }
        return post;
    }

    private CommentVO toVO(Comment c, List<Comment> children, Map<Long, String> nicknames) {
        return new CommentVO(
                c.getId(),
                c.getContent(),
                c.getUserId(),
                nicknames.getOrDefault(c.getUserId(), DELETED_USER),
                c.getRootId(),
                c.getParentId(),
                c.getReplyToUserId(),
                c.getReplyToUserId() == null
                        ? null
                        : nicknames.getOrDefault(c.getReplyToUserId(), DELETED_USER),
                c.getLikeCount(),
                c.getCreatedAt(),
                children.stream().map(child -> toVO(child, List.of(), nicknames)).toList()
        );
    }

    private Map<Long, String> nicknamesOf(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getNickname));
    }
}
