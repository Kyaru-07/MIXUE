<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List,java.util.Collections,java.math.BigDecimal,java.sql.SQLException,
                 com.mixue.bean.Role,com.mixue.bean.User,com.mixue.bean.Scope,com.mixue.bean.Kpi,
                 com.mixue.bean.StoreRank,com.mixue.bean.StockWarn,
                 com.mixue.service.ReportService,com.mixue.util.MenuItem" %>
<%!
    private static String money(BigDecimal v) {
        return String.format("¥%,.2f", v == null ? BigDecimal.ZERO : v);
    }
    private static String plain(BigDecimal v) {
        return v == null ? "0" : v.stripTrailingZeros().toPlainString();
    }
%>
<%
    User me = (User) session.getAttribute("loginUser");
    Role myRole = me == null ? null : Role.of(me.getRole());
    if (myRole == null || !myRole.isDashboardHome()) {
        response.sendRedirect(request.getContextPath() + "/secure/home.jsp");
        return;
    }
    List<MenuItem> items = MenuItem.forRole(myRole);
    Scope sc = Scope.of(myRole);

    Kpi kpi = new Kpi();
    List<StoreRank> ranks = Collections.emptyList();
    List<StockWarn> warns = Collections.emptyList();
    String loadError = null;
    try {
        kpi = ReportService.todaySummary(sc, me.getStoreId(), me.getRegion());
        ranks = ReportService.storeRank(sc, me.getStoreId(), me.getRegion(), 5);
        warns = ReportService.stockWarnings(sc, me.getStoreId(), me.getRegion());
    } catch (SQLException e) {
        loadError = "数据加载失败：" + e.getMessage();
    }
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

        <% if (loadError != null) { %>
        <div class="msg error"><%= loadError %></div>
        <% } %>

        <h2>今日概览</h2>
        <div class="kpi">
            <div class="kpi-item"><div class="kpi-num"><%= money(kpi.getAmount()) %></div><div class="kpi-lab">今日营业额</div></div>
            <div class="kpi-item"><div class="kpi-num"><%= kpi.getCups() %></div><div class="kpi-lab">今日杯数</div></div>
            <div class="kpi-item"><div class="kpi-num"><%= money(kpi.getAvgPrice()) %></div><div class="kpi-lab">客单价</div></div>
        </div>

        <h2>门店排行（前 5）</h2>
        <table class="table-users">
            <tr><th>门店</th><th>区域</th><th>营业额</th><th>杯数</th></tr>
<%  for (StoreRank r : ranks) { %>
            <tr>
                <td><%= r.getStoreName() %></td>
                <td><%= r.getRegion() == null ? "" : r.getRegion() %></td>
                <td><%= money(r.getAmount()) %></td>
                <td><%= r.getCups() %></td>
            </tr>
<%  } %>
<%  if (ranks.isEmpty()) { %>
            <tr><td colspan="4" class="empty">暂无门店数据</td></tr>
<%  } %>
        </table>

        <h2>库存预警</h2>
        <table class="table-users">
            <tr><th>门店</th><th>原料</th><th>单位</th><th>当前库存</th><th>预警值</th></tr>
<%  for (StockWarn w : warns) { %>
            <tr>
                <td><%= w.getStoreName() %></td>
                <td><%= w.getMaterialName() %></td>
                <td><%= w.getUnit() == null ? "" : w.getUnit() %></td>
                <td><%= plain(w.getQty()) %></td>
                <td><%= plain(w.getWarnQty()) %></td>
            </tr>
<%  } %>
<%  if (warns.isEmpty()) { %>
            <tr><td colspan="5" class="empty">暂无库存预警</td></tr>
<%  } %>
        </table>

        <p class="sub">数据为实时统计，统计口径为今天。</p>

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
