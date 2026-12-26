package com.ipcheck.app;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 纯净度评分（估算）：分数越高越纯净。纯逻辑，可桌面自测。 */
public class IpScore {
    public int score;
    public String grade;      // 纯净 / 一般 / 高风险
    public String typeLabel;  // 机房 / 家宽 / 移动网络 / 企业 / 未知
    public List<String> reasons = new ArrayList<>();

    private static final String[] CLOUD_KEYS = {
        "oracle", "amazon", "aws", "google", "microsoft", "azure", "cloudflare",
        "digitalocean", "hetzner", "ovh", "linode", "vultr", "alibaba", "aliyun",
        "tencent cloud", "baidu cloud", "huawei cloud", "zenlayer", "m247",
        "datacamp", "leaseweb", "choopa", "quadranet", "hosting", "data center",
        "datacenter", "cloud", "server"
    };

    /**
     * @param hosting ip-api hosting 标记（可为 null=未知）
     * @param proxy   ip-api proxy 标记（代理/VPN/Tor）
     * @param mobile  ip-api mobile 标记（移动网络）
     * @param connType ipwho.is connection.type：isp/hosting/business/education 等，可为 null
     * @param orgText 运营商+组织+ASN 文本，用于云厂商关键词匹配
     */
    public static IpScore evaluate(Boolean hosting, Boolean proxy, Boolean mobile,
                                   String connType, String orgText) {
        IpScore r = new IpScore();
        int s = 96;
        String type = connType == null ? "" : connType.toLowerCase(Locale.ROOT);
        String org = orgText == null ? "" : orgText.toLowerCase(Locale.ROOT);

        boolean isHosting = Boolean.TRUE.equals(hosting) || "hosting".equals(type);
        boolean isProxy = Boolean.TRUE.equals(proxy);
        boolean isMobile = Boolean.TRUE.equals(mobile);

        if (Boolean.TRUE.equals(hosting)) { s -= 45; r.reasons.add("ip-api 标记为机房/托管 IP（-45）"); }
        if ("hosting".equals(type)) {
            if (Boolean.TRUE.equals(hosting)) { s -= 10; r.reasons.add("ipwho.is 交叉确认机房类型（-10）"); }
            else { s -= 40; r.reasons.add("ipwho.is 标记为机房类型（-40）"); }
        }
        if (isProxy) { s -= 35; r.reasons.add("被标记为代理 / VPN 出口（-35）"); }

        String hit = null;
        for (String k : CLOUD_KEYS) if (org.contains(k)) { hit = k; break; }
        if (hit != null && isHosting) { s -= 15; r.reasons.add("运营商含云厂商特征「" + hit + "」（-15）"); }

        if ("business".equals(type)) { s -= 10; r.reasons.add("企业网络，非家宽（-10）"); }
        if ("education".equals(type)) { s -= 8; r.reasons.add("教育网，非家宽（-8）"); }

        if (isMobile && !isHosting && !isProxy) {
            s -= 5; r.reasons.add("移动网络，多人共享出口（-5）");
        }
        if ("isp".equals(type) && !isHosting && !isProxy) {
            r.reasons.add("运营商宽带类型（isp），无机房/代理标记");
        }
        if (hosting == null && proxy == null && type.isEmpty()) {
            if (s > 70) s = 70;
            r.reasons.add("机房/代理标记数据不足，评分封顶 70，仅供参考");
        }
        if (r.reasons.isEmpty()) r.reasons.add("未发现机房/代理标记");

        if (s < 2) s = 2;
        if (s > 98) s = 98;
        r.score = s;
        r.grade = s >= 75 ? "纯净" : (s >= 45 ? "一般" : "高风险");
        r.typeLabel = isHosting ? "机房" : isMobile ? "移动网络"
                : "isp".equals(type) ? "家宽"
                : "business".equals(type) ? "企业"
                : "education".equals(type) ? "教育网" : "未知";
        return r;
    }
}
