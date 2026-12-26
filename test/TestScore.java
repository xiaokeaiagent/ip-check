import com.ipcheck.app.IpScore;

public class TestScore {
    static int fails = 0;
    static void check(String name, IpScore r, int min, int max, String grade, String type) {
        boolean ok = r.score >= min && r.score <= max && grade.equals(r.grade) && type.equals(r.typeLabel);
        System.out.printf("%-28s score=%-3d grade=%s type=%s %s%n", name, r.score, r.grade, r.typeLabel, ok ? "PASS" : "FAIL");
        for (String s : r.reasons) System.out.println("    · " + s);
        if (!ok) fails++;
    }
    public static void main(String[] a) {
        // 甲骨文 129.153.79.79 实测: ip-api hosting=true proxy=false; ipwho type=hosting, Oracle
        check("Oracle 129.153.79.79",
            IpScore.evaluate(true, false, false, "hosting", "Oracle Corporation Oracle Cloud Infrastructure AS31898"),
            0, 44, "高风险", "机房");
        // 家宽样例 202.96.128.86 实测: hosting=false proxy=false; ipwho type=isp, Chinanet
        check("家宽 202.96.128.86",
            IpScore.evaluate(false, false, false, "isp", "Chinanet AS4134"),
            90, 98, "纯净", "家宽");
        // 8.8.8.8 实测: hosting=true proxy=true type=hosting Google
        check("Google DNS 8.8.8.8",
            IpScore.evaluate(true, true, false, "hosting", "Google LLC AS15169"),
            0, 20, "高风险", "机房");
        // 移动网络
        check("移动网络样例",
            IpScore.evaluate(false, false, true, "isp", "China Mobile AS9808"),
            85, 95, "纯净", "移动网络");
        // 家宽但被标代理
        check("家宽+代理标记",
            IpScore.evaluate(false, true, false, "isp", "Some ISP"),
            45, 74, "一般", "家宽");
        // 接口全未知兜底
        check("未知兜底",
            IpScore.evaluate(null, null, null, "", ""),
            45, 70, "一般", "未知");
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAIL");
        if (fails > 0) System.exit(1);
    }
}
