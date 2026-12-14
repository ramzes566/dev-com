package com.y1.community.post.controller;

import com.y1.community.post.dto.CreatePostRequest;
import com.y1.community.post.service.PostService;
import com.y1.community.post.vo.PostDetailVO;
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

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostDetailVO create(@AuthenticationPrincipal Long userId,
                               @Valid @RequestBody CreatePostRequest req) {
        return postService.create(userId, req);
    }

    @GetMapping("/{id}")
    public PostDetailVO detail(@PathVariable Long id) {
        return postService.detail(id);
    }
}