<p align="center"><img src="images/banner.png" alt="MyLuxCar LRC 同步歌詞解析" width="100%"></p>

<p align="center">
<a href="#使用"><b>使用</b></a>　・　
<a href="#測試"><b>測試</b></a>　・　
<a href="#參與"><b>參與</b></a>　・　
<a href="https://github.com/haomaitw/myluxcar-community"><b>社群</b></a>
</p>

[![自動檢查](https://github.com/haomaitw/myluxcar-lrc/actions/workflows/test.yml/badge.svg)](https://github.com/haomaitw/myluxcar-lrc/actions/workflows/test.yml)

# MyLuxCar LRC

LRC 同步歌詞解析，純 Java 11，沒有其他相依。

- 一行多個時間、逐字時間、`[offset]`
- 略過作詞、作曲等說明行
- 判斷每一行何時唱完，並找出間奏
- 依播放器回報的位置推算時間，歌詞不會來回跳動

**不包含歌詞，也不會連線取得歌詞。** 請自行確認歌詞來源的授權。

## 使用

```java
Lyrics l = LrcParser.parse(lrc, durationMs);   // 沒有可用的行時為 null

PlayClock clock = new PlayClock();
clock.report(positionMs, SystemClock.elapsedRealtime(), true, 1f, false);

int i = l.indexAt(clock.now(SystemClock.elapsedRealtime()));
```

## 測試

```bash
./test.sh
```

## 參與

參與方式見 [CONTRIBUTING](CONTRIBUTING.md)，安全問題見 [SECURITY](SECURITY.md)。所有公開專案的入口為 [myluxcar-community](https://github.com/haomaitw/myluxcar-community)。

## 授權

[Apache License 2.0](LICENSE)。
