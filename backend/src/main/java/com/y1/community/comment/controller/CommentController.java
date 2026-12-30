package com.y1.community.comment.controller;

import com.y1.community.comment.dto.CreateCommentRequest;
import com.y1.community.comment.service.CommentService;
import com.y1.community.comment.vo.CommentVO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/posts/{postId}/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public List<CommentVO> list(@PathVariable Long postId) {
        return commentService.listByPost(postId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentVO create(@AuthenticationPrincipal Long userId,
                            @PathVariable Long postId,
                            @Valid @RequestBody CreateCommentRequest req) {
        return commentService.create(userId, postId, req);
    }
}
