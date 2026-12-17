package com.y1.community.common;

import java.util.List;

/**
 * 统一分页外壳：只暴露前端需要的四个字段，不直接返回 MyBatis-Plus 的 Page。
 */
public record PageVO<T>(List<T> records, long total, long page, long size) {
}
