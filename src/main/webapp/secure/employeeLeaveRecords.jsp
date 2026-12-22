<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ page import="java.util.List,com.mixue.bean.User,com.mixue.bean.LeaveRecord" %>
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>离职记录 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<%
    User emp = (User) request.getAttribute("employee");
    List<LeaveRecord> records = (List<LeaveRecord>) request.getAttribute("records");
    String ctx = request.getContextPath();
%>
<div class="page page-wide">
    <div class="card">
        <h1>离职记录</h1>
        <p class="sub">员工：<%= emp.getRealName() %>（<%= emp.getUsername() %>） · 当前状态：<%= emp.getStatus() == 1 ? "在职" : "已离职" %></p>
        <table class="table-users">
            <tr><th>离职时间</th><th>复职时间</th><th>经办人</th><th>备注</th></tr>
<%
    if (records == null || records.isEmpty()) {
%>
            <tr><td colspan="4" class="empty">暂无离职记录</td></tr>
<%
    } else {
        for (LeaveRecord r : records) {
            String leave = r.getLeaveTime() == null ? "—"
                    : (r.getLeaveTime().toString().replace('T', ' ').length() > 16
                            ? r.getLeaveTime().toString().replace('T', ' ').substring(0, 16)
                            : r.getLeaveTime().toString().replace('T', ' '));
            String back = r.getReinstateTime() == null ? "至今未复职"
                    : (r.getReinstateTime().toString().replace('T', ' ').length() > 16
                            ? r.getReinstateTime().toString().replace('T', ' ').substring(0, 16)
                            : r.getReinstateTime().toString().replace('T', ' '));
%>
            <tr>
                <td><%= leave %></td>
                <td><%= back %></td>
                <td><%= r.getOperatorName() == null ? "—" : r.getOperatorName() %></td>
                <td><%= r.getRemark() == null ? "" : r.getRemark() %></td>
            </tr>
<%
        }
    }
%>
        </table>
        <div class="links"><a href="<%= ctx %>/secure/employeeList">返回员工管理</a></div>
    </div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
