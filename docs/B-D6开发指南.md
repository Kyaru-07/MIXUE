# B 方 D6 开发指南（12/20）：样式统一（公共片段）+ 驾驶舱联调 + 第二次集成

> 读者：B（李文欣）。分支 `feat/stock`。**开工先 `git fetch origin && git rebase origin/main`**（A 今天要把驾驶舱接上 `ReportService`）。
> 今天 B 的活只有一件半：
> 1. **样式统一**：D2 的 3 个 JSP（`materialList.jsp`、`productList.jsp`、`productEdit.jsp`）改掉手写的 `.topbar`，跟 D3/D4/D5 一样用 A 的公共片段 `common/header.jspf` / `common/nav.jspf` / `common/footer.jspf`，套 `<div class="page">`。
> 2. **联调**：把 A 的 `dashboard.jsp` 与 `ReportService` 的接口核对一遍（A 的代码不是 B 改的，B 只负责验证和回报问题）。
> 今天不做：新功能。D6 是「**② 第一次集成之后、③ 第二次集成**」的合拢日：所有页面都能从菜单点进去。

---

## 0. 开工先确认（2 分钟）

```bash
git fetch origin && git rebase origin/main
git log --oneline origin/main -3        # 看 A 今天推了什么
```

A 的驾驶舱（`secure/dashboard.jsp`）会调用 B 的 `ReportService`。**A 有两种可能写法**：

- 直接静态调用：`Kpi k = ReportService.todaySummary(scope, ...)`；
- 或者他在你 `ReportService` 上加了一个小 Servlet。

**你要做的**：打开 `origin/main` 上的 `secure/dashboard.jsp`，看它 import 了什么、调了哪个类的哪个方法，然后核对到 `ReportService` 的 5 个静态方法上：

| 驾驶舱用到的 | 签名（必须一致） |
|---|---|
| 今日汇总 | `ReportService.todaySummary(Scope, Integer storeId, String region)` |
| 门店排行 | `ReportService.storeRank(Scope, Integer storeId, String region, int limit)` |
| 库存预警 | `ReportService.stockWarnings(Scope, Integer storeId, String region)` |

对不上（少参数、带 int 的 limit 写成 10 硬编码、方法名不一样）→ **不要自己改 A 的 JSP**，先看是不是你 D5 的 `ReportService` 没按契约写；`ReportService` 是 B 的类，B 可以改它来适配 A 的实际调用，但改完要同步 `docs/CONTRACT.md` 第 4 节并告诉 A。**改 B 的类去适配，不动 A 的文件**。

---

## 1. 第一步：D2 三个 JSP 换成公共片段

A 的公共片段在 D2 之后才提交（`common/header.jspf`、`common/nav.jspf`、`common/footer.jspf`），D2 的 3 个 JSP 当时是手写 `.topbar`。现在统一。

### 1.1 改法（三个文件都是同一个套路）

**`materialList.jsp` / `productList.jsp`** 开头：

```jsp
<!-- 原来： -->
<body>
<div class="card page-wide">
    <div class="topbar">
        <span class="who">${sessionScope.loginUser.realName}<span>${sessionScope.loginUser.role}</span></span>
        <span><a href="${ctx}/secure/home.jsp">返回首页</a><a href="${ctx}/logout">退出登录</a></span>
    </div>
    <h1>...</h1>
<!-- 改成： -->
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
<div class="card">
    <h1>...</h1>
```

结尾补上多出来的一层 `</div>` 和 footer：

```jsp
</div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
```

**`productEdit.jsp`** 同样：`<body>` 后加两行 include，`<div class="card">` 外面包 `<div class="page">`，结尾 `</div>` + footer。

要点：
- include 的路径是**从 webapp 根**开始：`/common/header.jspf`。
- `header.jspf` 里有 `LoginFilter.LOGIN_USER` 的 user 取值（`loginUser`），所以**不用**再自己写 `.topbar`。
- 外层 `<div class="page">`（窄）或 `page-wide`（宽表格页）是 A 的 `style.css` 里现成的；表格页用 `page-wide`，表单页用 `page`。
- `nav.jspf` 会按 `MenuItem.forRole` 生成链接，所以页面里「返回首页」那种手写链接可以删掉。

### 1.2 顺手检查其余页面

把 `src/main/webapp/secure/` 里自己的页面过一遍，凡是 `<div class="topbar">` 手写块都要换掉：

```bash
grep -rn 'class="topbar"' src/main/webapp/secure/
```

期望只剩 A 的页面（`dashboard.jsp` / `home.jsp` / `storeList.jsp` … 它们本来就用片段）。B 的 `materialList.jsp`、`productList.jsp`、`productEdit.jsp` 应该全部命中改掉；`stockList.jsp`、`stockIn.jsp`、`stockAdjust.jsp`、`saleAdd.jsp`、`saleList.jsp`、`reportDaily.jsp` 在 D3–D5 写的时候就是片段，不受影响。

---

## 2. 第二步：联调检查（按顺序点一遍）

Eclipse：F5 刷新 → Project → Clean → 重启 Tomcat。

| # | 操作 | 期望 |
|---|---|---|
| 1 | `boss` 登录 | 落 `dashboard.jsp`；今日营业额/杯数/客单价 三个数字 + 门店排行表 + 库存预警清单**都有数**（不是写死的假数字） |
| 2 | `region` 登录 | 驾驶舱只显示本区（排行里只有华中一区的店） |
| 3 | `store1` 登录 | 落 `home.jsp`（业务选择页），卡片：员工管理/原料管理/库存查看/原料入库/库存调整/商品管理/出品录入/日报查看/修改密码（按角色过滤） |
| 4 | `staff1` 登录 | `home.jsp` 卡片只有：库存查看/出品录入/销售流水/日报查看/修改密码（**没有**原料/商品/员工/门店/入库/调整） |
| 5 | 依次点菜单 | 原料、商品、库存、入库、调整、出品、流水、日报 —— **全部 200，无 404**（路径要与 `MenuItem` 一致） |
| 6 | 造一笔今日销售后再看驾驶舱 | 数字跟着变（说明不是假数据） |
| 7 | 库存预警 | 光谷店糖浆 4.00（<6）出现在驾驶舱预警清单（如果 A 的 dashboard 有这块） |
| 8 | 样式 | 所有 B 页面的顶部是统一 topbar + 导航链接；页面宽度不挤；没有裸露的 CSS 类名 |

> 若第 5 条里有 404：先对照 `MenuItem.ALL` 的 path 表（A 的 `MenuItem.java`）和你 Servlet 的 `@WebServlet` —— 两边必须逐字一致。已知的路径表：
> `/secure/storeList`、`/secure/employeeList`、`/secure/material/list`、`/secure/product/list`、`/secure/stockList`、`/secure/stockIn`、`/secure/stockAdjust`、`/secure/saleAdd`、`/secure/saleList`、`/secure/reportDaily`、`/secure/password`。

---

## 3. 第三步：提交

```bash
git add src/main/webapp/secure/materialList.jsp src/main/webapp/secure/productList.jsp src/main/webapp/secure/productEdit.jsp
git commit -m "style(jsp): 原料/商品页面改用公共片段（header/nav/footer）"
git push
```

如果 D6 联调中改了 `ReportService` 去适配 A，加一句 `docs/CONTRACT.md` 同步并在群里说。

---

## 4. 今天结束时应满足

- B 的所有页面（原料/商品/库存/入库/调整/出品/流水/日报）**顶部统一**，没有手写 topbar
- 四种角色登录后都落到正确首页，菜单点进去全部 200
- 驾驶舱三个数字 + 排行 + 预警有真数据（由 B 的 `ReportService` 提供）
- 没有改 A 的文件（`dashboard.jsp`、`MenuItem`、`AuthFilter`、`style.css`）
- 下一次：D7 造数 + 8 条越权测试 + 18 张截图
