package com.mixue.util;

public class Validate {
    public static String checkPassword(String p) {
        if (p == null || p.isEmpty()) return "密码不能为空";
        if (p.length() < 8) return "密码长度至少 8 个字符（当前 " + p.length() + " 个）";
        int l = 0, u = 0, d = 0;
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c >= 'a' && c <= 'z') l++;
            else if (c >= 'A' && c <= 'Z') u++;
            else if (c >= '0' && c <= '9') d++;
        }
        if (l + u < 2) return "密码至少包含 2 个字母（当前 " + (l + u) + " 个）";
        if (u == 0) return "密码至少包含 1 个大写字母";
        if (l == 0) return "密码至少包含 1 个小写字母";
        if (d < 2) return "密码至少包含 2 个数字（当前 " + d + " 个）";
        return null;
    }
}
