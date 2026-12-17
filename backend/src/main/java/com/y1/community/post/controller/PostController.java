package com.y1.community.post.controller;

import com.y1.community.common.PageVO;
import com.y1.community.post.dto.CreatePostRequest;
import com.y1.community.post.dto.UpdatePostRequest;
import com.y1.community.post.service.PostService;
import com.y1.community.post.vo.PostDetailVO;
import com.y1.community.post.vo.PostSummaryVO;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    @GetMapping
    public PageVO<PostSummaryVO> list(@RequestParam(defaultValue = "1") int page,
                                      @RequestParam(defaultValue = "10") int size,
                                      @RequestParam(required = false) Long tagId) {
        return postService.list(page, size, tagId);
    }

    @GetMapping("/{id}")
    public PostDetailVO detail(@PathVariable Long id) {
        return postService.detail(id);
    }

    @PutMapping("/{id}")
    public PostDetailVO update(@AuthenticationPrincipal Long userId,
                               @PathVariable Long id,
                               @Valid @RequestBody UpdatePostRequest req) {
        return postService.update(userId, id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        postService.delete(userId, id);
    }
}
