package com.y1.community.post.service;

import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.commonmark.renderer.text.TextContentRenderer;
import org.springframework.stereotype.Component;

@Component
public class MarkdownService {

    private final Parser parser = Parser.builder().build();

    /**
     * escapeHtml(true)：把原始 HTML 当文本转义，防 XSS 的核心开关。
     * sanitizeUrls(true)：过滤 javascript: 之类的危险链接。
     */
    private final HtmlRenderer htmlRenderer = HtmlRenderer.builder()
            .escapeHtml(true)
            .sanitizeUrls(true)
            .build();

    private final TextContentRenderer textRenderer = TextContentRenderer.builder().build();

    /** Markdown → 安全 HTML，存进 content_html */
    public String toHtml(String markdown) {
        Node document = parser.parse(markdown);
        return htmlRenderer.render(document);
    }

    /** Markdown → 纯文本摘要，存进 summary；超长截断加省略号 */
    public String toSummary(String markdown, int maxLength) {
        String text = textRenderer.render(parser.parse(markdown))
                .replaceAll("\\s+", " ")
                .trim();
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "…";
    }
}