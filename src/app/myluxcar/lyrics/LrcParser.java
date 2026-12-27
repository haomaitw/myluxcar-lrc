package app.myluxcar.lyrics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 解析 LRC：一行多個時間、逐字時間、[offset]，並略過作詞作曲等說明行。每個方法都不會連線。 */
public final class LrcParser {
    private LrcParser() {}
    private static final Pattern TAG = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]");
    private static final Pattern WORD = Pattern.compile("[<\\[](\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?[>\\]]");
    private static final Pattern OFFSET = Pattern.compile("(?im)^\\s*\\[offset:\\s*([+-]?\\d{1,6})\\s*\\]");
    private static final Pattern CREDIT = Pattern.compile("(?i)^\\s*(作詞|作词|作曲|編曲|编曲|製作人?|制作人?|監製|监制|詞|词|曲|演唱|原唱|混音|和聲|和声|吉他|貝斯|贝斯|鼓|鋼琴|钢琴|弦樂|弦乐|錄音|录音|母帶|母带|出品|發行|发行|OP|SP|ISRC|Lyrics?|Lyricist|Composer|Arranger|Producer|Written)\\s*(by)?\\s*[：:]");
    static final int MAX_LINES = 600, MAX_CHARS = 120;

    static boolean credit(String s) { return CREDIT.matcher(s).find(); }

    private static long ms(Matcher m) {
        long v = Integer.parseInt(m.group(1)) * 60_000L + Integer.parseInt(m.group(2)) * 1000L;
        String f = m.group(3);
        if (f != null) v += Math.round(Integer.parseInt(f) * 1000 / Math.pow(10, f.length()));
        return v;
    }

    private static final class Raw { long t; String text; int[] f; long[] s, e; }

    /** 解析 LRC；沒有可用的行時回傳 null。durMs 為歌曲長度（毫秒），不知道時填 0。 */
    public static Lyrics parse(String lrc, long durMs) { return synced(lrc, durMs, "", "", true); }

    /** 同上，並略過開頭的「歌名 - 歌手」行。wordTiming 為 false 時不使用逐字時間。 */
    public static Lyrics parse(String lrc, long durMs, String title, String artist, boolean wordTiming) {
        return synced(lrc, durMs, title == null ? "" : title, artist == null ? "" : artist, wordTiming);
    }

    static Lyrics synced(String lrc, long durMs, String title, String artist, boolean sure) {
        if (lrc == null) return null;
        long off = 0;
        Matcher om = OFFSET.matcher(lrc);
        if (om.find()) off = Math.max(-30_000, Math.min(30_000, Long.parseLong(om.group(1).replace("+", ""))));
        boolean jp = Text.kana(lrc);
        String nt = Text.norm(title), na = Text.norm(artist);
        List<Raw> raw = new ArrayList<>();
        for (String ln : lrc.split("\\r?\\n")) {
            if (raw.size() >= MAX_LINES * 2) break;
            Matcher m = TAG.matcher(ln);
            List<Long> ts = new ArrayList<>();
            int at = 0;
            while (m.find() && m.start() == at) { ts.add(Math.max(0, ms(m) - off)); at = m.end(); }
            if (ts.isEmpty()) continue;
            Raw w = words(ln.substring(at), off, ts.get(0));
            for (int i = 0; i < ts.size(); i++) {
                Raw r = new Raw();
                r.t = ts.get(i); r.text = w.text;
                if (i == 0 && ts.size() == 1) { r.f = w.f; r.s = w.s; r.e = w.e; }
                raw.add(r);
            }
        }
        Collections.sort(raw, (a, b) -> Long.compare(a.t, b.t));
        List<Lyrics.Line> out = new ArrayList<>();
        long prev = -1000;
        for (int i = 0; i < raw.size() && out.size() < MAX_LINES; i++) {
            Raw r = raw.get(i);
            if (r.text.isEmpty() || credit(r.text) || r.t - prev < 50) continue;
            String n = Text.norm(r.text);
            if (n.isEmpty()) continue;
            if (out.isEmpty() && !nt.isEmpty() && !na.isEmpty() && (n.equals(nt + na) || n.equals(na + nt))) continue;
            long next = -1;
            for (int j = i + 1; j < raw.size(); j++) if (raw.get(j).t > r.t + 50) { next = raw.get(j).t; break; }
            long sing = 2500 + 450L * units(r.text);
            long end = r.s != null && r.e[r.e.length - 1] > r.t ? r.e[r.e.length - 1] : r.t + sing;
            if (next > 0) end = Math.min(end, next); else if (durMs > r.t) end = Math.min(end, durMs);
            String text = jp ? r.text : trad(r.text);
            if (r.f != null) for (int k = 0; k < r.e.length; k++) r.e[k] = Math.max(r.s[k], Math.min(r.e[k], next > 0 ? next : r.e[k]));
            out.add(new Lyrics.Line(r.t, Math.max(end, r.t + 300), text, r.f, r.s, r.e));
            prev = r.t;
        }
        return out.isEmpty() ? null : new Lyrics(Collections.unmodifiableList(out), true, sure);
    }

    /** 沒有時間的純文字歌詞。 */
    public static Lyrics plain(String s) {
        if (s == null) return null;
        boolean jp = Text.kana(s);
        List<Lyrics.Line> out = new ArrayList<>();
        for (String ln : s.split("\\r?\\n")) {
            String t = clip(ln.trim());
            if (t.isEmpty() || credit(t) || out.size() >= MAX_LINES) continue;
            out.add(new Lyrics.Line(0, 0, jp ? t : trad(t), null, null, null));
        }
        return out.isEmpty() ? null : new Lyrics(Collections.unmodifiableList(out), false, false);
    }

    private static String trad(String s) { String t = Text.trad(s); return t != null && t.length() == s.length() ? t : s; }
    private static String clip(String s) { return s.length() > MAX_CHARS ? s.substring(0, MAX_CHARS) : s; }

    private static int units(String s) {
        int u = 0; boolean in = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean l = c < 0x2E80 && Character.isLetterOrDigit(c);
            if (l && !in) u++; else if (!l && Character.isLetterOrDigit(c)) u++;
            in = l;
        }
        return u;
    }

    private static Raw words(String body, long off, long lineT) {
        Raw r = new Raw();
        Matcher m = WORD.matcher(body);
        StringBuilder sb = new StringBuilder();
        List<Integer> f = new ArrayList<>(); List<Long> s = new ArrayList<>(), e = new ArrayList<>();
        int at = 0; long cur = lineT; boolean any = false;
        while (true) {
            boolean more = m.find();
            String seg = body.substring(at, more ? m.start() : body.length());
            long t = more ? Math.max(0, ms(m) - off) : -1;
            if (!seg.isEmpty() && !(sb.length() == 0 && seg.trim().isEmpty())) {
                if (sb.length() == 0) seg = seg.replaceAll("^\\s+", "");
                f.add(sb.length()); s.add(cur); e.add(more ? Math.max(cur, t) : cur + 600);
                sb.append(seg);
            }
            if (!more) break;
            any = true; cur = Math.max(cur, t); at = m.end();
        }
        int n = sb.length();
        while (n > 0 && Character.isWhitespace(sb.charAt(n - 1))) n--;
        r.text = clip(sb.substring(0, n));
        if (any) {
            int k = 0;
            while (k < f.size() && f.get(k) < r.text.length()) k++;
            if (k > 1) {
                r.f = new int[k]; r.s = new long[k]; r.e = new long[k];
                for (int i = 0; i < k; i++) { r.f[i] = f.get(i); r.s[i] = s.get(i); r.e[i] = e.get(i); }
            }
        }
        return r;
    }
}
