package app.myluxcar.lyrics;

/** 以播放器回報的位置推算目前時間，避免歌詞來回跳動。時間單位為毫秒，atMs 使用單調時鐘。 */
public final class PlayClock {
    private static final long JUMP = 700, COARSE_SPAN = 2600, COARSE_STALE = 20_000;
    private double pos; private long at, lastReport; private float speed = 1; private boolean playing, coarse, known;
    private long shown = Long.MIN_VALUE;

    public void reset() { known = false; playing = false; pos = 0; shown = Long.MIN_VALUE; }
    public boolean known() { return known; }
    public boolean playing() { return known && playing; }

    /** 播放器回報一次位置。只知道整秒時 isCoarse 填 true。回傳是否應視為跳轉。 */
    public boolean report(long x, long atMs, boolean play, float sp, boolean isCoarse) {
        if (x < 0) { boolean had = known; reset(); return had; }
        if (sp <= 0 || Float.isNaN(sp)) sp = 1;
        boolean jump = false;
        double est = known ? raw(atMs) : 0, e = x - est;
        if (!known) { set(isCoarse && play ? x + 500 : x, atMs); jump = true; }
        else if (isCoarse) {
            if (e > 0) { jump = e > 1500; set(x + (jump ? 500 : 0), atMs); }
            else if (e < -COARSE_SPAN) { set(x + (play ? 500 : 0), atMs); jump = true; }
            else set(est, atMs);
        } else if (Math.abs(e) > JUMP) { set(x, atMs); jump = true; }
        else set(play && playing ? est + e * 0.5 : x, atMs);
        known = true; playing = play; speed = sp; coarse = isCoarse; lastReport = atMs;
        if (jump) shown = Long.MIN_VALUE;
        return jump;
    }

    private void set(double p, long t) { pos = p; at = t; }
    private double raw(long now) {
        if (!playing) return pos;
        long d = Math.max(0, now - at);
        if (coarse) d = Math.min(d, Math.max(0, lastReport + COARSE_STALE - at));
        return pos + d * (double) speed;
    }

    public long now(long t) {
        long r = Math.round(raw(t));
        if (playing && r < shown && shown - r < JUMP) return shown;
        return shown = r;
    }
    public boolean stale(long t) { return coarse && playing && t - lastReport >= COARSE_STALE; }
    public float speed() { return speed; }
}
