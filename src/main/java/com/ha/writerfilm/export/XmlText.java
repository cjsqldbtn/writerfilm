package com.ha.writerfilm.export;

/** XML 문서(DOCX, XHTML)에 넣을 텍스트 처리 */
final class XmlText {
    private XmlText() {
    }

    /**
     * XML 1.0에서 쓸 수 없는 문자(탭/줄바꿈 이외의 제어 문자, U+FFFE/U+FFFF, 짝 없는 서로게이트)를 지운다.
     * 이런 문자가 남아 있으면 Word가 문서를 열지 못하거나 XHTML 파싱이 실패한다.
     */
    static String clean(String s) {
        if (s == null || s.isEmpty()) {
            return "";
        }
        StringBuilder sb = null;
        int len = s.length();
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            boolean ok;
            if (Character.isHighSurrogate(c)) {
                ok = i + 1 < len && Character.isLowSurrogate(s.charAt(i + 1));
                if (ok) {
                    if (sb != null) {
                        sb.append(c).append(s.charAt(i + 1));
                    }
                    i++;
                    continue;
                }
            } else if (Character.isLowSurrogate(c)) {
                ok = false;
            } else {
                ok = c == '\t' || c == '\n' || c == '\r' || (c >= 0x20 && c != 0xFFFE && c != 0xFFFF);
            }
            if (!ok && sb == null) {
                sb = new StringBuilder(len);
                sb.append(s, 0, i);
            } else if (ok && sb != null) {
                sb.append(c);
            }
        }
        return sb == null ? s : sb.toString();
    }

    /** 텍스트 노드/속성 값용 이스케이프 (&amp; &lt; &gt; &quot; &#39;). 쓸 수 없는 문자는 먼저 지운다. */
    static String escape(String s) {
        String cleaned = clean(s);
        StringBuilder sb = new StringBuilder(cleaned.length() + 16);
        for (int i = 0; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
