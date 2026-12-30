package cn.vv5.shanlan;
import java.util.function.Supplier;

final class ReportParts {
    static String display(String v) {
        if (v == null || v.isEmpty() || v.length() > 24) return "未显示";
        for (int i = 0; i < v.length(); i++) {
            char ch = v.charAt(i);
            if ((ch >= '0' && ch <= '9') || (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z') || (ch >= '\u3400' && ch <= '\u4dbf')
                || (ch >= '\u4e00' && ch <= '\u9fff') || " °℃%+.,_/-".indexOf(ch) >= 0) continue;
            return "未显示";
        }
        return v;
    }
    static String section(String name, Supplier<String> source) {
        try {
            String text = source.get();
            if (text != null) return text.endsWith("\n") ? text : text + "\n";
            return name + " 暂无数据\n";
        } catch (RuntimeException e) {
            return name + " 未读取：" + e.getClass().getSimpleName() + "\n";
        }
    }
}
