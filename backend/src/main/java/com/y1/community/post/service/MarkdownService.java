package com.y1.community.post.service;

import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Code;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.Node;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.Text;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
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

    /** Markdown → 安全 HTML，存进 content_html */
    public String toHtml(String markdown) {
        Node document = parser.parse(markdown);
        return htmlRenderer.render(document);
    }

    /** Markdown → 纯文本摘要，存进 summary；超长截断加省略号 */
    public String toSummary(String markdown, int maxLength) {
        PlainTextVisitor visitor = new PlainTextVisitor();
        parser.parse(markdown).accept(visitor);
        String text = visitor.text().replaceAll("\\s+", " ").trim();
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "…";
    }

    /** 只取真正的文本节点，原始 HTML 块/内联标签整体丢弃，摘要里不会残留 "<" */
    private static final class PlainTextVisitor extends AbstractVisitor {

        private final StringBuilder sb = new StringBuilder();

        String text() {
            return sb.toString();
        }

        @Override
        public void visit(Text text) {
            sb.append(text.getLiteral());
        }

        @Override
        public void visit(Code code) {
            sb.append(code.getLiteral());
        }

        @Override
        public void visit(FencedCodeBlock codeBlock) {
            sb.append(codeBlock.getLiteral());
        }

        @Override
        public void visit(IndentedCodeBlock codeBlock) {
            sb.append(codeBlock.getLiteral());
        }

        @Override
        public void visit(SoftLineBreak softLineBreak) {
            sb.append(' ');
        }

        @Override
        public void visit(HardLineBreak hardLineBreak) {
            sb.append(' ');
        }
    }
}