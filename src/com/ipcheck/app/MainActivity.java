package com.ipcheck.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private boolean dark;
    private EditText ipBox;
    private LinearLayout resultCard, historyCard, historyList;
    private TextView statusPill, scoreBig, gradeTv, detailTv, reasonsTv;
    private View scoreDot;
    private ProgressBar progress;
    private Button myBtn, queryBtn;
    private ScrollView scroll;
    private String lastResultText = "";
    private boolean busy = false;

    private int bg() { return dark ? Color.rgb(13, 15, 22) : Color.rgb(244, 245, 251); }
    private int card() { return dark ? Color.rgb(27, 30, 42) : Color.WHITE; }
    private int textMain() { return dark ? Color.rgb(245, 246, 250) : Color.rgb(21, 23, 34); }
    private int textSub() { return dark ? Color.rgb(158, 164, 182) : Color.rgb(104, 110, 128); }
    private int border() { return dark ? Color.rgb(45, 50, 68) : Color.rgb(226, 229, 242); }
    private int inputBg() { return dark ? Color.rgb(20, 23, 33) : Color.rgb(248, 249, 253); }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        getWindow().setStatusBarColor(Color.rgb(49, 46, 129));
        getWindow().setNavigationBarColor(bg());

        scroll = new ScrollView(this);
        scroll.setBackgroundColor(bg());
        scroll.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(root);

        // ===== 渐变头部 =====
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable grad = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.rgb(49, 46, 129), Color.rgb(99, 102, 241), Color.rgb(168, 85, 247)});
        grad.setCornerRadii(new float[]{0, 0, 0, 0, dp(30), dp(30), dp(30), dp(30)});
        header.setBackground(grad);
        header.setElevation(dp(8));
        header.setPadding(dp(24), dp(30), dp(24), dp(26));
        header.addView(tv("IP 纯净度检测", 28, Color.WHITE, true));
        TextView sub = tv("打开自动测当前出口 IP · 开着节点测的就是节点 IP", 13,
                Color.argb(225, 255, 255, 255), false);
        sub.setPadding(0, dp(5), 0, dp(14));
        header.addView(sub);
        statusPill = tv("正在检测当前出口 IP…", 12.5f, Color.WHITE, true);
        statusPill.setBackground(roundBg(Color.argb(48, 255, 255, 255), 999));
        statusPill.setPadding(dp(14), dp(7), dp(14), dp(7));
        header.addView(statusPill, new LinearLayout.LayoutParams(-2, -2));
        root.addView(header);
        animateIn(header, 0);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(18), dp(18), dp(36));
        root.addView(body);

        // ===== 查询卡片 =====
        LinearLayout queryCard = makeCard();
        queryCard.addView(sectionTitle("① 查询 IP"));
        queryCard.addView(hint("留空点「测我的 IP」测当前出口；也可输入任意 IP 查询。"));
        ipBox = new EditText(this);
        ipBox.setHint("例如：129.153.79.79（留空测自己）");
        ipBox.setSingleLine(true);
        styleInput(ipBox);
        queryCard.addView(ipBox, lp(0, dp(10)));
        LinearLayout row = hRow();
        myBtn = chipButton("🌐 测我的 IP");
        myBtn.setOnClickListener(v -> query(""));
        queryBtn = chipButton("🔍 查询输入的 IP");
        queryBtn.setOnClickListener(v -> {
            String ip = ipBox.getText().toString().trim();
            if (ip.isEmpty()) { toast("先输入 IP，或点「测我的 IP」"); shake(ipBox); return; }
            if (!isIpLike(ip)) { toast("IP 格式不对"); shake(ipBox); return; }
            query(ip);
        });
        row.addView(myBtn, weightLp(0, dp(8)));
        row.addView(queryBtn, weightLp(0, 0));
        queryCard.addView(row, lp(dp(12), 0));
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(true);
        progress.setVisibility(View.GONE);
        queryCard.addView(progress, lp(dp(14), 0));
        body.addView(queryCard);
        animateIn(queryCard, 90);

        // ===== 结果卡片 =====
        resultCard = makeCard();
        resultCard.setVisibility(View.GONE);
        resultCard.addView(sectionTitle("② 检测结果"));
        LinearLayout scoreRow = hRow();
        scoreRow.setGravity(Gravity.CENTER_VERTICAL);
        scoreDot = new View(this);
        scoreDot.setBackground(roundBg(Color.GRAY, 999));
        scoreRow.addView(scoreDot, new LinearLayout.LayoutParams(dp(18), dp(18)));
        scoreBig = tv("--", 44, textMain(), true);
        scoreBig.setPadding(dp(14), 0, dp(6), 0);
        scoreRow.addView(scoreBig);
        LinearLayout gradeCol = new LinearLayout(this);
        gradeCol.setOrientation(LinearLayout.VERTICAL);
        gradeTv = tv("", 18, textMain(), true);
        gradeCol.addView(gradeTv);
        gradeCol.addView(tv("纯净度评分 / 100（越高越纯净）", 12, textSub(), false));
        scoreRow.addView(gradeCol);
        resultCard.addView(scoreRow, lp(dp(8), dp(4)));
        detailTv = tv("", 14, textMain(), false);
        detailTv.setLineSpacing(dp(4), 1f);
        resultCard.addView(detailTv, lp(dp(6), 0));
        reasonsTv = tv("", 12.5f, textSub(), false);
        reasonsTv.setLineSpacing(dp(3), 1f);
        resultCard.addView(reasonsTv, lp(dp(12), 0));
        LinearLayout row2 = hRow();
        Button copyBtn = chipButton("📄 复制结果");
        copyBtn.setOnClickListener(v -> copyResult());
        Button shareBtn = chipButton("↗ 分享");
        shareBtn.setOnClickListener(v -> shareResult());
        row2.addView(copyBtn, weightLp(0, dp(8)));
        row2.addView(shareBtn, weightLp(0, 0));
        resultCard.addView(row2, lp(dp(14), 0));
        body.addView(resultCard, lp(dp(14), 0));

        // ===== 历史记录 =====
        historyCard = makeCard();
        LinearLayout hHead = hRow();
        hHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView hTitle = sectionTitle("③ 历史记录");
        hHead.addView(hTitle, weightLp(0, 0));
        TextView clearTv = tv("清空", 13, Color.rgb(99, 102, 241), true);
        clearTv.setPadding(dp(10), dp(4), dp(2), dp(4));
        clearTv.setOnClickListener(v -> {
            prefs().edit().remove("history").apply();
            renderHistory();
            toast("已清空历史");
        });
        hHead.addView(clearTv);
        historyCard.addView(hHead);
        historyList = new LinearLayout(this);
        historyList.setOrientation(LinearLayout.VERTICAL);
        historyCard.addView(historyList, lp(dp(6), 0));
        body.addView(historyCard, lp(dp(14), 0));
        animateIn(historyCard, 170);
        renderHistory();

        TextView foot = tv("数据来自 ip-api.com / ipwho.is / ipapi.co 免费接口交叉查询\n评分为估算，非官方结论；同一 IP 各家口径可能不同",
                12, textSub(), false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(dp(8), dp(20), dp(8), 0);
        body.addView(foot);

        setContentView(scroll);
        // 打开自动测当前出口
        query("");
    }

    // ---------- 查询 ----------
    private void query(final String targetIp) {
        if (busy) return;
        busy = true;
        progress.setVisibility(View.VISIBLE);
        statusPill.setText(targetIp.isEmpty() ? "正在检测当前出口 IP…" : "正在查询 " + targetIp + " …");
        new Thread(() -> {
            Result r = fetch(targetIp);
            runOnUiThread(() -> {
                busy = false;
                progress.setVisibility(View.GONE);
                if (r == null) {
                    statusPill.setText("检测失败：网络不通或接口限流，稍后重试");
                    toast("检测失败，检查网络后重试");
                    return;
                }
                showResult(r);
                saveHistory(r);
                renderHistory();
            });
        }).start();
    }

    private static class Result {
        String ip = "", country = "", region = "", city = "", isp = "", org = "", asn = "";
        String connType = "", timezone = "";
        Boolean hosting, proxy, mobile;
        String sources = "";
        IpScore score;
    }

    private Result fetch(String targetIp) {
        Result r = new Result();
        boolean anyOk = false;
        StringBuilder src = new StringBuilder();

        // 1) ip-api.com：proxy/hosting/mobile 标记（免费版仅 http）
        try {
            String url = "http://ip-api.com/json/" + targetIp
                    + "?fields=status,message,country,regionName,city,isp,org,as,proxy,hosting,mobile,timezone,query";
            JSONObject j = new JSONObject(httpGet(url));
            if ("success".equals(j.optString("status"))) {
                anyOk = true; src.append("ip-api ✓  ");
                r.ip = j.optString("query");
                r.country = j.optString("country");
                r.region = j.optString("regionName");
                r.city = j.optString("city");
                r.isp = j.optString("isp");
                r.org = j.optString("org");
                r.asn = j.optString("as");
                r.timezone = j.optString("timezone");
                if (j.has("hosting")) r.hosting = j.optBoolean("hosting");
                if (j.has("proxy")) r.proxy = j.optBoolean("proxy");
                if (j.has("mobile")) r.mobile = j.optBoolean("mobile");
            } else src.append("ip-api ✗  ");
        } catch (Exception e) { src.append("ip-api ✗  "); }

        // 2) ipwho.is：connection.type 交叉
        try {
            JSONObject j = new JSONObject(httpGet("https://ipwho.is/" + targetIp));
            if (j.optBoolean("success")) {
                anyOk = true; src.append("ipwho.is ✓  ");
                if (r.ip.isEmpty()) r.ip = j.optString("ip");
                if (r.country.isEmpty()) r.country = j.optString("country");
                if (r.region.isEmpty()) r.region = j.optString("region");
                if (r.city.isEmpty()) r.city = j.optString("city");
                JSONObject conn = j.optJSONObject("connection");
                if (conn != null) {
                    r.connType = conn.optString("type");
                    if (r.isp.isEmpty()) r.isp = conn.optString("isp");
                    if (r.org.isEmpty()) r.org = conn.optString("org");
                    if (r.asn.isEmpty() && conn.optInt("asn") > 0) r.asn = "AS" + conn.optInt("asn");
                }
                JSONObject tz = j.optJSONObject("timezone");
                if (r.timezone.isEmpty() && tz != null) r.timezone = tz.optString("id");
            } else src.append("ipwho.is ✗  ");
        } catch (Exception e) { src.append("ipwho.is ✗  "); }

        // 3) ipapi.co：位置/运营商交叉（限流时跳过）
        try {
            JSONObject j = new JSONObject(httpGet("https://ipapi.co/" + targetIp + (targetIp.isEmpty() ? "json/" : "/json/")));
            if (!j.optBoolean("error") && j.has("ip")) {
                anyOk = true; src.append("ipapi.co ✓");
                if (r.ip.isEmpty()) r.ip = j.optString("ip");
                if (r.country.isEmpty()) r.country = j.optString("country_name");
                if (r.city.isEmpty()) r.city = j.optString("city");
                if (r.org.isEmpty()) r.org = j.optString("org");
                if (r.asn.isEmpty()) r.asn = j.optString("asn");
            } else src.append("ipapi.co ✗(限流)");
        } catch (Exception e) { src.append("ipapi.co ✗"); }

        if (!anyOk || r.ip.isEmpty()) return null;
        r.sources = src.toString().trim();
        r.score = IpScore.evaluate(r.hosting, r.proxy, r.mobile, r.connType,
                r.isp + " " + r.org + " " + r.asn);
        return r;
    }

    private String httpGet(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setRequestProperty("User-Agent", "IpCheck/1.0 Android");
        InputStream in = c.getInputStream();
        BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();
        return sb.toString();
    }

    private void showResult(Result r) {
        int color = r.score.score >= 75 ? Color.rgb(22, 163, 74)
                : r.score.score >= 45 ? Color.rgb(217, 164, 0) : Color.rgb(220, 38, 38);
        statusPill.setText("出口 IP：" + r.ip + " · " + r.score.typeLabel + " · " + r.score.grade);
        scoreBig.setText(String.valueOf(r.score.score));
        scoreBig.setTextColor(color);
        scoreDot.setBackground(roundBg(color, 999));
        gradeTv.setText(r.score.grade + " · " + r.score.typeLabel);
        gradeTv.setTextColor(color);

        String loc = joinNonEmpty(" ", r.country, r.region, r.city);
        StringBuilder d = new StringBuilder();
        d.append("IP：").append(r.ip).append("\n");
        d.append("位置：").append(loc.isEmpty() ? "未知" : loc).append("\n");
        d.append("运营商：").append(r.isp.isEmpty() ? "未知" : r.isp).append("\n");
        if (!r.org.isEmpty() && !r.org.equals(r.isp)) d.append("组织：").append(r.org).append("\n");
        d.append("ASN：").append(r.asn.isEmpty() ? "未知" : r.asn).append("\n");
        d.append("类型：").append(r.score.typeLabel)
         .append(Boolean.TRUE.equals(r.mobile) ? "（移动网络）" : "").append("\n");
        d.append("代理/VPN：").append(r.proxy == null ? "未知" : r.proxy ? "⚠️ 是" : "否").append("\n");
        d.append("机房标记：").append(r.hosting == null ? "未知" : r.hosting ? "⚠️ 是（机房IP）" : "否");
        if (!r.timezone.isEmpty()) d.append("\n时区：").append(r.timezone);
        detailTv.setText(d.toString());

        StringBuilder why = new StringBuilder("评分依据（估算）：\n");
        for (String s : r.score.reasons) why.append("· ").append(s).append("\n");
        why.append("数据源：").append(r.sources);
        reasonsTv.setText(why.toString());

        lastResultText = "IP 纯净度检测\n" + d + "\n纯净度评分：" + r.score.score + "/100（" + r.score.grade + "）\n" + why;

        if (resultCard.getVisibility() != View.VISIBLE) {
            resultCard.setVisibility(View.VISIBLE);
            resultCard.setAlpha(0f);
            resultCard.setTranslationY(dp(24));
            resultCard.animate().alpha(1f).translationY(0).setDuration(380)
                    .setInterpolator(new DecelerateInterpolator()).start();
        }
        scroll.postDelayed(() -> scroll.smoothScrollTo(0, resultCard.getTop() - dp(12)), 120);
    }

    // ---------- 历史 ----------
    private SharedPreferences prefs() { return getSharedPreferences("ipcheck", MODE_PRIVATE); }

    private void saveHistory(Result r) {
        try {
            JSONArray arr = new JSONArray(prefs().getString("history", "[]"));
            JSONArray out = new JSONArray();
            JSONObject o = new JSONObject();
            o.put("ip", r.ip); o.put("score", r.score.score);
            o.put("grade", r.score.grade); o.put("type", r.score.typeLabel);
            o.put("loc", joinNonEmpty(" ", r.country, r.city));
            o.put("time", new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(new Date()));
            out.put(o);
            for (int i = 0; i < arr.length() && out.length() < 20; i++) {
                JSONObject old = arr.optJSONObject(i);
                if (old != null && !r.ip.equals(old.optString("ip"))) out.put(old);
            }
            prefs().edit().putString("history", out.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void renderHistory() {
        historyList.removeAllViews();
        try {
            JSONArray arr = new JSONArray(prefs().getString("history", "[]"));
            if (arr.length() == 0) {
                historyList.addView(tv("暂无记录，检测后自动保存（最多 20 条）", 13, textSub(), false));
                return;
            }
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                final String ip = o.optString("ip");
                int sc = o.optInt("score");
                int color = sc >= 75 ? Color.rgb(22, 163, 74) : sc >= 45 ? Color.rgb(217, 164, 0) : Color.rgb(220, 38, 38);
                LinearLayout row = hRow();
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackground(roundStroke(inputBg(), 14));
                row.setPadding(dp(14), dp(11), dp(14), dp(11));
                View dot = new View(this);
                dot.setBackground(roundBg(color, 999));
                row.addView(dot, new LinearLayout.LayoutParams(dp(10), dp(10)));
                TextView t = tv(ip + "  ·  " + o.optString("type") + "  ·  " + o.optString("loc"), 13.5f, textMain(), false);
                t.setPadding(dp(10), 0, 0, 0);
                row.addView(t, weightLp(0, 0));
                row.addView(tv(sc + "分 " + o.optString("time"), 12.5f, textSub(), true));
                row.setOnClickListener(v -> { ipBox.setText(ip); query(ip); });
                pressFeedback(row);
                historyList.addView(row, lp(i == 0 ? 4 : 8, 0));
            }
        } catch (Exception ignored) {}
    }

    // ---------- 复制/分享 ----------
    private void copyResult() {
        if (lastResultText.isEmpty()) { toast("还没有结果"); return; }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("ipcheck", lastResultText));
        toast("已复制");
    }

    private void shareResult() {
        if (lastResultText.isEmpty()) { toast("还没有结果"); return; }
        android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(android.content.Intent.EXTRA_TEXT, lastResultText);
        startActivity(android.content.Intent.createChooser(i, "分享检测结果"));
    }

    // ---------- 工具 ----------
    private boolean isIpLike(String s) {
        if (s.contains(":")) return s.matches("[0-9a-fA-F:]+"); // IPv6 粗检
        String[] p = s.split("\\.");
        if (p.length != 4) return false;
        for (String x : p) {
            try { int v = Integer.parseInt(x); if (v < 0 || v > 255) return false; }
            catch (NumberFormatException e) { return false; }
        }
        return true;
    }

    private String joinNonEmpty(String sep, String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p == null || p.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append(sep);
            sb.append(p.trim());
        }
        return sb.toString();
    }

    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    private TextView tv(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView sectionTitle(String s) { return tv(s, 16, textMain(), true); }

    private TextView hint(String s) {
        TextView t = tv(s, 12.5f, textSub(), false);
        t.setPadding(0, dp(4), 0, 0);
        return t;
    }

    private LinearLayout makeCard() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable g = new GradientDrawable();
        g.setColor(card()); g.setCornerRadius(dp(22));
        g.setStroke(dp(1), border());
        c.setBackground(g);
        c.setElevation(dp(3));
        c.setPadding(dp(18), dp(16), dp(18), dp(18));
        return c;
    }

    private LinearLayout hRow() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        return r;
    }

    private LinearLayout.LayoutParams lp(int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top); p.bottomMargin = dp(bottom);
        return p;
    }

    private LinearLayout.LayoutParams weightLp(int top, int right) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.topMargin = dp(top); p.rightMargin = dp(right);
        return p;
    }

    private GradientDrawable roundBg(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private GradientDrawable roundStroke(int fill, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill); g.setCornerRadius(dp(radiusDp));
        g.setStroke(dp(1), border());
        return g;
    }

    private void styleInput(EditText e) {
        e.setTextSize(14);
        e.setTextColor(textMain());
        e.setHintTextColor(textSub());
        e.setBackground(roundStroke(inputBg(), 16));
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
    }

    private Button chipButton(String s) {
        Button b = new Button(this);
        b.setText(s); b.setTextSize(14); b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(Color.rgb(99, 102, 241));
        b.setBackground(roundStroke(dark ? Color.rgb(35, 38, 58) : Color.rgb(238, 240, 255), 999));
        b.setPadding(dp(8), dp(12), dp(8), dp(12));
        pressFeedback(b);
        return b;
    }

    private void pressFeedback(View v) {
        v.setOnTouchListener((view, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN)
                view.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
            else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL)
                view.animate().scaleX(1f).scaleY(1f).setDuration(160)
                        .setInterpolator(new OvershootInterpolator(2f)).start();
            return false;
        });
    }

    private void animateIn(View v, int delay) {
        v.setAlpha(0f); v.setTranslationY(dp(28));
        v.animate().alpha(1f).translationY(0).setStartDelay(delay).setDuration(420)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private void shake(View v) {
        v.animate().translationX(dp(8)).setDuration(50).withEndAction(() ->
            v.animate().translationX(dp(-8)).setDuration(50).withEndAction(() ->
                v.animate().translationX(0).setDuration(50).start()).start()).start();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
}
