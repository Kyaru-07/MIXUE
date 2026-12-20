package com.mixue.util;

public class Validate {

    /** 密码规则：8 位以上，至少 2 个字母（含 1 大写 1 小写）、至少 2 个数字 */
    public static String checkPassword(String p) {
        return checkComplex(p, "密码");
    }

    /** 用户名：复杂度与密码一致，另外保持字符集（字母、数字、下划线）和 30 位上限 */
    public static String checkUsername(String u) {
        if (u == null || u.isEmpty()) {
            return "用户名不能为空";
        }
        if (u.length() > 30) {
            return "用户名长度不能超过 30 个字符";
        }
        if (!u.matches("[A-Za-z0-9_]+")) {
            return "用户名只能包含字母、数字、下划线";
        }
        return checkComplex(u, "用户名");
    }

    private static String checkComplex(String v, String label) {
        if (v == null || v.isEmpty()) {
            return label + "不能为空";
        }
        if (v.length() < 8) {
            return label + "长度至少 8 个字符（当前 " + v.length() + " 个）";
        }
        int l = 0, u = 0, d = 0;
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            if (c >= 'a' && c <= 'z') l++;
            else if (c >= 'A' && c <= 'Z') u++;
            else if (c >= '0' && c <= '9') d++;
        }
        if (l + u < 2) {
            return label + "至少包含 2 个字母（当前 " + (l + u) + " 个）";
        }
        if (u == 0) {
            return label + "至少包含 1 个大写字母";
        }
        if (l == 0) {
            return label + "至少包含 1 个小写字母";
        }
        if (d < 2) {
            return label + "至少包含 2 个数字（当前 " + d + " 个）";
        }
        return null;
    }
}
