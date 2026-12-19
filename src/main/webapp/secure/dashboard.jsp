<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List,com.mixue.bean.Role,com.mixue.bean.User,com.mixue.util.MenuItem" %>
<%
    User me = (User) session.getAttribute("loginUser");
    Role myRole = me == null ? null : Role.of(me.getRole());
    if (myRole == null || !myRole.isDashboardHome()) {
        response.sendRedirect(request.getContextPath() + "/secure/home.jsp");
        return;
    }
    List<MenuItem> items = MenuItem.forRole(myRole);
%>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>驾驶舱</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
    <div class="card">
        <h1>驾驶舱</h1>
        <p class="sub"><%= me.getRealName() %>（<%= myRole.getLabel() %>），欢迎回来</p>

        <h2>今日概览</h2>
        <div class="kpi">
            <div class="kpi-item"><div class="kpi-num">¥8,960.00</div><div class="kpi-lab">今日营业额</div></div>
            <div class="kpi-item"><div class="kpi-num">1,280</div><div class="kpi-lab">今日杯数</div></div>
            <div class="kpi-item"><div class="kpi-num">¥7.00</div><div class="kpi-lab">客单价</div></div>
        </div>

        <h2>门店排行（前 5）</h2>
        <table class="table-users">
            <tr><th>门店</th><th>区域</th><th>营业额</th><th>杯数</th></tr>
            <tr><td>中心店</td><td>华东</td><td>¥3,280.00</td><td>468</td></tr>
            <tr><td>万达店</td><td>华东</td><td>¥2,460.00</td><td>351</td></tr>
            <tr><td>火车站店</td><td>华北</td><td>¥1,880.00</td><td>269</td></tr>
            <tr><td>大学城店</td><td>华北</td><td>¥1,340.00</td><td>192</td></tr>
            <tr><td>高新店</td><td>华北</td><td>¥980.00</td><td>140</td></tr>
        </table>

        <h2>库存预警</h2>
        <table class="table-users">
            <tr><th>门店</th><th>原料</th><th>单位</th><th>当前库存</th><th>预警值</th></tr>
            <tr><td>中心店</td><td>珍珠</td><td>千克</td><td>5.0</td><td>20.0</td></tr>
            <tr><td>万达店</td><td>椰果</td><td>千克</td><td>3.5</td><td>15.0</td></tr>
            <tr><td>火车站店</td><td>柠檬</td><td>千克</td><td>8.0</td><td>25.0</td></tr>
        </table>

        <p class="sub">当前为静态示例数据，接入 ReportService 后替换为实时统计。</p>

        <h2>功能入口</h2>
        <div class="actions">
<% for (MenuItem m : items) { %>
            <a class="btn btn-secondary" href="${pageContext.request.contextPath}<%= m.getPath() %>"><%= m.getLabel() %></a>
<% } %>
        </div>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
