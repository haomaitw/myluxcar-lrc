import app.myluxcar.lyrics.*;

public final class LrcTest {
    static int n, bad;
    static void ok(String what, boolean pass) { n++; if (!pass) { bad++; System.out.println("失敗：" + what); } }

    static final String SONG = "[00:10.00]沿著河堤慢慢開\n[00:15.50]路燈一盞一盞亮起來\n[00:21.00]\n[00:40.00]把窗戶打開一點點\n[00:45.00]讓晚風坐在副駕駛座\n";

    public static void main(String[] a) {
        Lyrics l = LrcParser.parse("[00:00.10]作詞：某人\n[00:01.00]河堤 - 測試樂團\n" + SONG, 60_000, "河堤", "測試樂團", true);
        ok("行數", l.lines.size() == 4);
        ok("開始前", l.indexAt(9_999) == -1);
        ok("第一行", l.indexAt(10_000) == 0 && l.indexAt(15_499) == 0);
        ok("最後一行", l.indexAt(99_000) == 3);
        ok("間奏", l.gapStart(1) > 15_500 && l.gapStart(0) == -1);
        l = LrcParser.parse("[offset:+500]\n" + SONG, 60_000);
        ok("offset", l.lines.get(0).start == 9_500);
        l = LrcParser.parse("[00:10.00][00:30.00]副歌重複一次\n[00:20.00]中間這句", 40_000);
        ok("一行多個時間", l.lines.size() == 3 && l.lines.get(2).start == 30_000);
        l = LrcParser.parse("[00:05.00]<00:05.00>風<00:05.50>吹<00:06.00>過<00:08.00>", 9_000);
        ok("逐字", l.wordsAt(0) && Math.abs(l.lines.get(0).sung(5_250) - 0.5f) < 0.01f);
        l = LrcParser.parse("[00:05.00]<00:05.00>風<00:05.50>吹", 9_000, "", "", false);
        ok("關閉逐字", !l.wordsAt(0));
        ok("空內容", LrcParser.parse("", 0) == null && LrcParser.parse(null, 0) == null && LrcParser.parse("亂碼[[[<<", 0) == null);
        ok("純文字", !LrcParser.plain("第一行\n第二行").synced);
        PlayClock c = new PlayClock();
        c.report(1_000, 0, true, 1f, false);
        ok("推算", c.now(500) == 1_500);
        ok("小誤差不算跳轉", !c.report(1_900, 1_000, true, 1f, false));
        ok("拖曳算跳轉", c.report(60_000, 1_100, true, 1f, false));
        c.report(60_000, 1_200, false, 1f, false);
        ok("暫停", c.now(9_000) == 60_000 && !c.playing());
        System.out.println(n + " 項，失敗 " + bad);
        if (bad > 0) System.exit(1);
    }
}
