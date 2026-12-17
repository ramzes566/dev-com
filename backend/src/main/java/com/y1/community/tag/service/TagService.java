package com.y1.community.tag.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.y1.community.tag.entity.PostTag;
import com.y1.community.tag.entity.Tag;
import com.y1.community.tag.mapper.PostTagMapper;
import com.y1.community.tag.mapper.TagMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TagService {

    private static final int MAX_TAGS = 5;
    private static final int MAX_NAME_LENGTH = 30;

    private final TagMapper tagMapper;
    private final PostTagMapper postTagMapper;

    public TagService(TagMapper tagMapper, PostTagMapper postTagMapper) {
        this.tagMapper = tagMapper;
        this.postTagMapper = postTagMapper;
    }

    /** 绑定标签：清洗、去重、最多 5 个；不存在的标签自动创建 */
    @Transactional
    public void bind(Long postId, List<String> names) {
        if (names == null || names.isEmpty()) {
            return;
        }
        Set<String> cleaned = new LinkedHashSet<>();
        for (String raw : names) {
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            String name = raw.trim();
            if (name.length() > MAX_NAME_LENGTH) {
                name = name.substring(0, MAX_NAME_LENGTH);
            }
            cleaned.add(name);
        }
        int count = 0;
        for (String name : cleaned) {
            if (++count > MAX_TAGS) {
                break;
            }
            Long tagId = findOrCreate(name);
            PostTag link = new PostTag();
            link.setPostId(postId);
            link.setTagId(tagId);
            postTagMapper.insert(link);
            tagMapper.update(null, Wrappers.<Tag>lambdaUpdate()
                    .eq(Tag::getId, tagId)
                    .setSql("post_count = post_count + 1"));
        }
    }

    /** 解绑并回退计数 */
    @Transactional
    public void unbind(Long postId) {
        List<PostTag> links = postTagMapper.selectList(
                Wrappers.<PostTag>lambdaQuery().eq(PostTag::getPostId, postId));
        if (links.isEmpty()) {
            return;
        }
        postTagMapper.delete(Wrappers.<PostTag>lambdaQuery().eq(PostTag::getPostId, postId));
        for (PostTag link : links) {
            tagMapper.update(null, Wrappers.<Tag>lambdaUpdate()
                    .eq(Tag::getId, link.getTagId())
                    .setSql("post_count = GREATEST(post_count - 1, 0)"));
        }
    }

    public List<String> namesOf(Long postId) {
        return namesByPostIds(List.of(postId)).getOrDefault(postId, List.of());
    }

    /** 一次查完一批帖子的标签，避免列表 N+1 */
    public Map<Long, List<String>> namesByPostIds(List<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return Map.of();
        }
        List<PostTag> links = postTagMapper.selectList(
                Wrappers.<PostTag>lambdaQuery().in(PostTag::getPostId, postIds));
        if (links.isEmpty()) {
            return Map.of();
        }
        List<Long> tagIds = links.stream().map(PostTag::getTagId).distinct().toList();
        Map<Long, String> tagNames = tagMapper.selectBatchIds(tagIds).stream()
                .collect(Collectors.toMap(Tag::getId, Tag::getName));

        Map<Long, List<String>> result = new HashMap<>();
        for (PostTag link : links) {
            String name = tagNames.get(link.getTagId());
            if (name != null) {
                result.computeIfAbsent(link.getPostId(), k -> new ArrayList<>()).add(name);
            }
        }
        return result;
    }

    private Long findOrCreate(String name) {
        Tag existing = tagMapper.selectOne(Wrappers.<Tag>lambdaQuery().eq(Tag::getName, name));
        if (existing != null) {
            return existing.getId();
        }
        Tag tag = new Tag();
        tag.setName(name);
        tag.setPostCount(0);
        try {
            tagMapper.insert(tag);
            return tag.getId();
        } catch (DuplicateKeyException e) {
            // 并发下两个请求同时建同名标签，唯一键兜底
            Tag again = tagMapper.selectOne(Wrappers.<Tag>lambdaQuery().eq(Tag::getName, name));
            return again.getId();
        }
    }
}
