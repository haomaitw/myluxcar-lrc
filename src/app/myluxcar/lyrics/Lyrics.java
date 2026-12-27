package app.myluxcar.lyrics;

import java.util.List;

/** 一首歌的歌詞，建立後不會改變。 */
public final class Lyrics {
    public static final class Line {
        public final long start, end;
        public final String text;
        final int[] segFrom; final long[] segStart, segEnd;
        Line(long start, long end, String text, int[] f, long[] s, long[] e) {
            this.start = start; this.end = end; this.text = text; segFrom = f; segStart = s; segEnd = e;
        }
        public boolean hasWords() { return segFrom != null; }

        /** 時間 t 時已唱到第幾個字，小數為該字的進度。 */
        public float sung(long t) {
            if (segFrom == null) return t >= start ? text.length() : 0;
            float r = 0;
            for (int k = 0; k < segFrom.length; k++) {
                int a = segFrom[k], b = k + 1 < segFrom.length ? segFrom[k + 1] : text.length();
                if (t >= segEnd[k]) { r = b; continue; }
                if (t > segStart[k]) r = a + (b - a) * (t - segStart[k]) / (float) Math.max(1, segEnd[k] - segStart[k]);
                break;
            }
            return r;
        }
    }

    public final List<Line> lines;

    public final boolean synced;

    /** 逐字時間是否可用。 */
    public final boolean sure;

    Lyrics(List<Line> lines, boolean synced, boolean sure) { this.lines = lines; this.synced = synced; this.sure = sure; }

    public boolean wordsAt(int i) { return sure && synced && i >= 0 && i < lines.size() && lines.get(i).hasWords(); }

    /** 時間 t 時的行號；第一行開始前為 -1。 */
    public int indexAt(long t) {
        int lo = 0, hi = lines.size() - 1, r = -1;
        while (lo <= hi) { int m = (lo + hi) >>> 1; if (lines.get(m).start <= t) { r = m; lo = m + 1; } else hi = m - 1; }
        return r;
    }

    static final long GAP = 6000;

    /** 第 i 行之後有 6 秒以上間奏時，回傳間奏開始時間，否則為 -1。 */
    public long gapStart(int i) {
        if (!synced || i + 1 >= lines.size()) return -1;
        long a = i < 0 ? 0 : lines.get(i).end;
        return lines.get(i + 1).start - a >= GAP ? a : -1;
    }
}
