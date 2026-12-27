package app.myluxcar.lyrics;

import java.text.Normalizer;
import java.util.Locale;

/** 文字整理。需要簡轉繁時以 setHan 提供轉換器；含假名的歌詞不轉換。 */
public final class Text {
    private Text() {}

    public interface Han { String toTrad(String s); String toSimp(String s); }
    private static volatile Han han = new Han() { public String toTrad(String s) { return s; } public String toSimp(String s) { return s; } };
    public static void setHan(Han h) { if (h != null) han = h; }

    static String trad(String s) { try { return han.toTrad(s); } catch (Throwable t) { return s; } }
    static String simp(String s) { try { return han.toSimp(s); } catch (Throwable t) { return s; } }

    static boolean kana(String s) { for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c >= 0x3041 && c <= 0x30FA) return true; } return false; }

    static String norm(String s) { return s == null ? "" : fold(simp(Normalizer.normalize(s, Normalizer.Form.NFKC))); }

    static String fold(String s) {
        s = Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        s = Normalizer.normalize(s, Normalizer.Form.NFD);
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (Character.isLetterOrDigit(c)) b.append(c); }
        return b.toString();
    }
}
