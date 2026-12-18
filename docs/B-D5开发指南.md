# B 方 D5 开发指南（12/19）：报表（ReportDao / ReportService / 日报页）

> 读者：B（李文欣）。分支 `feat/stock`。**开工先 `git fetch origin && git rebase origin/main`**。
> 今天交付：`ProductRank` 新 DTO、`ReportDao` 3 个方法填实现 + 新增 2 个方法、`ReportService`（全静态，A 的驾驶舱要用）、`ReportServlet`、`reportDaily.jsp`。
> 今天**不做**：驾驶舱 `dashboard.jsp` 接线（D6，A 的活，B 只需保证 `ReportService` 的方法能编译、能调）。
> 本指南与 `docs/CONTRACT.md` 第 4 节一致；冲突以契约为准。

---

## 0. 今天的契约变更（已写进 `CONTRACT.md` 修订记录）

| 变更 | 说明 |
|---|---|
| 新增 DTO `ProductRank { productId, productName, cups, amount }` | 日报的「今日商品排行」 |
| `ReportService` 定为 **`public final class` + 全静态方法**（`ReportService.todaySummary(...)` 这样调），风格同 A 的 `StoreService` / `UserService` | A 的 JSP 直接调静态方法，不用 new |
| `stockWarnings` 加第 3 个参数 `String region`（`stockWarnings(Scope, Integer storeId, String region)`） | 原来只有 (scope, storeId)，区域经理需要按 region 过滤，与另两个方法签名对齐 |
| `ReportService` 新增 `dailySummary(Scope, Integer storeId, String region, Integer staffId)` 和 `productRank(Scope, Integer storeId, String region, Integer staffId)` | 日报页要 SELF（店员本人）口径；驾驶舱的三个方法没有 staffId |

`ReportService` 的**对外签名**（A 的驾驶舱按这个写，不要改）：

```java
public static Kpi todaySummary(Scope scope, Integer storeId, String region) throws SQLException;
public static List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit) throws SQLException;
public static List<StockWarn> stockWarnings(Scope scope, Integer storeId, String region) throws SQLException;
public static Kpi dailySummary(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException;
public static List<ProductRank> productRank(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException;
```

---

## 先把 D5 要学的东西讲明白

### 1. 「今天」的日期口径

统一用这一句（别用 Java 传 `LocalDate` 当参数，SQL 里直接用 MySQL 的 `CURDATE()`）：

```sql
x.created_at >= CURDATE() AND x.created_at < CURDATE() + INTERVAL 1 DAY
```

`CURDATE()` 是服务器当天 0 点，`< 明天 0 点` 比 `DATE(created_at)=CURDATE()` 更能走索引（`idx_store_time`）。

### 2. 四种 Scope 在报表里的样子

| Scope | 条件 | 谁 |
|---|---|---|
| ALL | 无 | 老板 → 全司 |
| REGION | `AND s.region = ?` | 区域经理 → 本区 |
| STORE | `AND s.id = ?` | 店长 → 本店 |
| SELF | `AND x.staff_id = ?` | 店员 → 本人 |

报表的 SQL 都是 `FROM sale x JOIN store s ON s.id = x.store_id`（`s` 是 store 别名，和契约一致）；`stockWarnings` 是 `FROM stock k JOIN store s …`。`SELF` 在报表里一定有 `x.staff_id`（因为 `x` 是 sale），所以和其它模块不同，这里**不用**按本店降级。

### 3. 聚合 SQL 的三个坑

1. **`SUM` 空表返回 NULL**：要 `COALESCE(SUM(x.amount), 0)`，否则 Java 里 `rs.getBigDecimal("amount")` 拿到 null → 页面 `${kpi.amount}` 空白，`avgPrice` 还会 NPE。
2. **`storeRank` 用 `LEFT JOIN`**：今天没卖出东西的店也要出现在排行里（数量 0）。`LEFT JOIN sale x ON x.store_id = s.id AND x.created_at …`（日期条件放 ON 里，不能放 WHERE，否则 LEFT JOIN 退化成 INNER JOIN）。
3. **`GROUP BY` 要全列出来**：MySQL 8 默认 `ONLY_FULL_GROUP_BY`，`SELECT s.id, s.name, s.region` 就要 `GROUP BY s.id, s.name, s.region`。

### 4. 客单价

`avgPrice = amount / cups`，`cups == 0` 时返回 `BigDecimal.ZERO`（不要除以 0）。

---

## 1. 第一步：`ProductRank`（新 DTO）

路径 `src/main/java/com/mixue/bean/ProductRank.java`：

```java
package com.mixue.bean;

import java.math.BigDecimal;

/** 日报：今日商品排行的一行。 */
public class ProductRank {
	private int productId;
	private String productName;
	private int cups;
	private BigDecimal amount;

	public int getProductId() {
		return productId;
	}

	public void setProductId(int productId) {
		this.productId = productId;
	}

	public String getProductName() {
		return productName;
	}

	public void setProductName(String productName) {
		this.productName = productName;
	}

	public int getCups() {
		return cups;
	}

	public void setCups(int cups) {
		this.cups = cups;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}
}
```
```

（`docs/CONTRACT.md` 第 4 节已列。）

---

## 2. 第二步：`ReportDao`

路径 `src/main/java/com/mixue/dao/ReportDao.java`。D1 有 3 个空壳（`todaySummary`、`storeRank`、`stockWarnings`）——**签名改两处**（`stockWarnings` 加 `region` 参数，见上）并新增 `dailySummary`、`productRank`。

```java
package com.mixue.dao;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.mixue.bean.Kpi;
import com.mixue.bean.ProductRank;
import com.mixue.bean.Scope;
import com.mixue.bean.StockWarn;
import com.mixue.bean.StoreRank;

/**
 * 报表查询：今日汇总 / 门店排行 / 库存预警 / 商品排行。
 * 日期口径固定为「今天」：x.created_at >= CURDATE() AND x.created_at < CURDATE() + INTERVAL 1 DAY。
 * Scope 条件：REGION → s.region = ?；STORE → s.id = ?；SELF → x.staff_id = ?；ALL → 无条件。
 */
public class ReportDao {

	/** 今日营业汇总（驾驶舱用，BOSS/REGION）。 */
	public Kpi todaySummary(Scope scope, Integer storeId, String region) throws SQLException {
		return summary(scope, storeId, region, null);
	}

	/** 今日营业汇总（日报用，四种角色：STAFF 传自己的 staffId）。 */
	public Kpi dailySummary(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException {
		return summary(scope, storeId, region, staffId);
	}

	private Kpi summary(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException {
		String sql = "SELECT COALESCE(SUM(x.amount), 0) AS amount, COALESCE(SUM(x.qty), 0) AS cups"
				+ " FROM sale x JOIN store s ON s.id = x.store_id"
				+ " WHERE x.created_at >= CURDATE() AND x.created_at < CURDATE() + INTERVAL 1 DAY"
				+ scopeSql(scope);
		Kpi k = new Kpi();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bindScope(ps, 1, scope, storeId, region, staffId);
			try (ResultSet rs = ps.executeQuery()) {
				if (rs.next()) {
					k.setAmount(rs.getBigDecimal("amount"));
					k.setCups(rs.getInt("cups"));
				}
			}
		}
		k.setAvgPrice(avg(k.getAmount(), k.getCups()));
		return k;
	}

	/** 今日门店排行（前 limit 行）。 */
	public List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit) throws SQLException {
		String sql = "SELECT s.id AS store_id, s.name AS store_name, s.region,"
				+ " COALESCE(SUM(x.amount), 0) AS amount, COALESCE(SUM(x.qty), 0) AS cups"
				+ " FROM store s"
				+ " LEFT JOIN sale x ON x.store_id = s.id"
				+ "   AND x.created_at >= CURDATE() AND x.created_at < CURDATE() + INTERVAL 1 DAY"
				+ " WHERE 1 = 1" + scopeSql(scope)
				+ " GROUP BY s.id, s.name, s.region"
				+ " ORDER BY amount DESC, s.id"
				+ " LIMIT ?";
		List<StoreRank> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			int i = bindScope(ps, 1, scope, storeId, region, null);
			ps.setInt(i, limit);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					StoreRank r = new StoreRank();
					r.setStoreId(rs.getInt("store_id"));
					r.setStoreName(rs.getString("store_name"));
					r.setRegion(rs.getString("region"));
					r.setAmount(rs.getBigDecimal("amount"));
					r.setCups(rs.getInt("cups"));
					rows.add(r);
				}
			}
		}
		return rows;
	}

	/** 库存预警（qty < warn_qty）。 */
	public List<StockWarn> stockWarnings(Scope scope, Integer storeId, String region) throws SQLException {
		String sql = "SELECT s.id AS store_id, s.name AS store_name,"
				+ " m.id AS material_id, m.name AS material_name, m.unit,"
				+ " k.qty, m.warn_qty"
				+ " FROM stock k"
				+ " JOIN store s ON s.id = k.store_id"
				+ " JOIN material m ON m.id = k.material_id"
				+ " WHERE k.qty < m.warn_qty" + scopeSql(scope)
				+ " ORDER BY s.id, m.id";
		List<StockWarn> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bindScope(ps, 1, scope, storeId, region, null);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					StockWarn w = new StockWarn();
					w.setStoreId(rs.getInt("store_id"));
					w.setStoreName(rs.getString("store_name"));
					w.setMaterialId(rs.getInt("material_id"));
					w.setMaterialName(rs.getString("material_name"));
					w.setUnit(rs.getString("unit"));
					w.setQty(rs.getBigDecimal("qty"));
					w.setWarnQty(rs.getBigDecimal("warn_qty"));
					rows.add(w);
				}
			}
		}
		return rows;
	}

	/** 今日商品排行（日报用）。 */
	public List<ProductRank> productRank(Scope scope, Integer storeId, String region, Integer staffId)
			throws SQLException {
		String sql = "SELECT p.id AS product_id, p.name AS product_name,"
				+ " COALESCE(SUM(x.qty), 0) AS cups, COALESCE(SUM(x.amount), 0) AS amount"
				+ " FROM sale x"
				+ " JOIN product p ON p.id = x.product_id"
				+ " JOIN store s ON s.id = x.store_id"
				+ " WHERE x.created_at >= CURDATE() AND x.created_at < CURDATE() + INTERVAL 1 DAY"
				+ scopeSql(scope)
				+ " GROUP BY p.id, p.name"
				+ " ORDER BY cups DESC, p.id";
		List<ProductRank> rows = new ArrayList<>();
		try (Connection conn = DBUtil.getConnection();
				PreparedStatement ps = conn.prepareStatement(sql)) {
			bindScope(ps, 1, scope, storeId, region, staffId);
			try (ResultSet rs = ps.executeQuery()) {
				while (rs.next()) {
					ProductRank r = new ProductRank();
					r.setProductId(rs.getInt("product_id"));
					r.setProductName(rs.getString("product_name"));
					r.setCups(rs.getInt("cups"));
					r.setAmount(rs.getBigDecimal("amount"));
					rows.add(r);
				}
			}
		}
		return rows;
	}

	private String scopeSql(Scope scope) {
		if (scope == Scope.REGION) {
			return " AND s.region = ?";
		}
		if (scope == Scope.STORE) {
			return " AND s.id = ?";
		}
		if (scope == Scope.SELF) {
			return " AND x.staff_id = ?";
		}
		return "";
	}

	private int bindScope(PreparedStatement ps, int i, Scope scope, Integer storeId, String region,
			Integer staffId) throws SQLException {
		if (scope == Scope.REGION) {
			ps.setString(i++, region);
		} else if (scope == Scope.STORE) {
			ps.setInt(i++, storeId);
		} else if (scope == Scope.SELF) {
			ps.setInt(i++, staffId == null ? -1 : staffId);
		}
		return i;
	}

	private BigDecimal avg(BigDecimal amount, int cups) {
		if (amount == null || cups <= 0) {
			return BigDecimal.ZERO;
		}
		return amount.divide(BigDecimal.valueOf(cups), 2, RoundingMode.HALF_UP);
	}
}
```
```

要点：
- `todaySummary` 和 `dailySummary` 共用私有 `summary(scope, storeId, region, staffId)`。
- `storeRank` 的 `LIMIT ?` 放在最后，参数顺序：`bindScope` 之后是 limit。
- `stockWarnings` 是 `k.qty < m.warn_qty`（`StockView.isWarning` 同一口径）。
- 所有方法 `throws SQLException`，由 Service/Servlet 处理。

---

## 3. 第三步：`ReportService`（全静态）

路径 `src/main/java/com/mixue/service/ReportService.java`：

```java
package com.mixue.service;

import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Kpi;
import com.mixue.bean.ProductRank;
import com.mixue.bean.Scope;
import com.mixue.bean.StockWarn;
import com.mixue.bean.StoreRank;
import com.mixue.dao.ReportDao;

/**
 * 报表服务。方法全部 static，风格与 A 的 StoreService / UserService 一致，A 的 dashboard.jsp 可直接调用。
 *
 * 驾驶舱（A 调）：
 *   ReportService.todaySummary(scope, storeId, region)
 *   ReportService.storeRank(scope, storeId, region, limit)
 *   ReportService.stockWarnings(scope, storeId, region)
 *
 * 日报页（B 的 ReportServlet 调）：
 *   ReportService.dailySummary(scope, storeId, region, staffId)
 *   ReportService.productRank(scope, storeId, region, staffId)
 */
public final class ReportService {

	private static final ReportDao DAO = new ReportDao();

	private ReportService() {
	}

	public static Kpi todaySummary(Scope scope, Integer storeId, String region) throws SQLException {
		return DAO.todaySummary(scope, storeId, region);
	}

	public static List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit)
			throws SQLException {
		return DAO.storeRank(scope, storeId, region, limit);
	}

	public static List<StockWarn> stockWarnings(Scope scope, Integer storeId, String region) throws SQLException {
		return DAO.stockWarnings(scope, storeId, region);
	}

	public static Kpi dailySummary(Scope scope, Integer storeId, String region, Integer staffId)
			throws SQLException {
		return DAO.dailySummary(scope, storeId, region, staffId);
	}

	public static List<ProductRank> productRank(Scope scope, Integer storeId, String region, Integer staffId)
			throws SQLException {
		return DAO.productRank(scope, storeId, region, staffId);
	}
}
```
```

- A 的驾驶舱（D6）会写：`Kpi k = ReportService.todaySummary(scope, user.getStoreId(), user.getRegion());`
- 本类只做转发 + 处理异常；`throws SQLException` 由调用方 catch。

---

## 4. 第四步：`ReportServlet` + `reportDaily.jsp`

### 4.1 `ReportServlet`

路径 `src/main/java/com/mixue/servlet/ReportServlet.java`：

```java
package com.mixue.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.mixue.bean.Role;
import com.mixue.bean.Scope;
import com.mixue.bean.User;
import com.mixue.service.ReportService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * 日报页 /secure/reportDaily（REPORT_VIEW）。
 * 四种角色各看各的口径：BOSS 全司 / REGION 本区 / STORE 本店 / STAFF 本人。
 * 口径完全由 session 里的登录人决定，页面参数不参与过滤。
 */
@WebServlet("/secure/reportDaily")
public class ReportServlet extends HttpServlet {
	private static final long serialVersionUID = 1L;

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		User user = currentUser(req);
		if (user == null) {
			resp.sendRedirect(req.getContextPath() + "/login.jsp");
			return;
		}
		Scope scope = Scope.of(Role.of(user.getRole()));
		Integer staffId = scope == Scope.SELF ? user.getId() : null;
		try {
			req.setAttribute("kpi", ReportService.dailySummary(scope, user.getStoreId(), user.getRegion(), staffId));
			req.setAttribute("productRank",
					ReportService.productRank(scope, user.getStoreId(), user.getRegion(), staffId));
			req.getRequestDispatcher("/secure/reportDaily.jsp").forward(req, resp);
		} catch (SQLException e) {
			throw new ServletException(e);
		}
	}

	private User currentUser(HttpServletRequest req) {
		HttpSession session = req.getSession(false);
		return session == null ? null : (User) session.getAttribute("loginUser");
	}
}
```
```

要点：
- `/secure/reportDaily`，权限 `REPORT_VIEW`（A 的 `AuthFilter` 前缀 `/secure/report`）。
- `staffId = scope == Scope.SELF ? user.getId() : null`，只有店员是本人。
- 页面参数（`storeId` 之类）一律不读——口径只看 session。

### 4.2 `reportDaily.jsp`

```jsp
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>日报 - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="page page-wide">
	<div class="card">
		<h1>今日日报</h1>
		<p class="sub">老板看全司，区域经理看本区，店长看本店，店员看本人（口径由登录人决定）</p>

		<table class="table-users">
			<thead>
				<tr><th>今日营业额</th><th>今日杯数</th><th>客单价</th></tr>
			</thead>
			<tbody>
				<tr>
					<td>¥${kpi.amount}</td>
					<td>${kpi.cups}</td>
					<td>¥${kpi.avgPrice}</td>
				</tr>
			</tbody>
		</table>

		<h2 style="margin-top:24px">今日商品排行</h2>
		<table class="table-users">
			<thead>
				<tr><th>商品</th><th>杯数</th><th>金额</th></tr>
			</thead>
			<tbody>
				<c:forEach var="r" items="${productRank}">
					<tr>
						<td>${r.productName}</td>
						<td>${r.cups}</td>
						<td>¥${r.amount}</td>
					</tr>
				</c:forEach>
				<c:if test="${empty productRank}">
					<tr><td colspan="3" class="empty">今日暂无销售</td></tr>
				</c:if>
			</tbody>
		</table>
	</div>
</div>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
```

---

## 5. 第五步：跑起来验证

```bash
javac -encoding UTF-8 -d /tmp/mixue-check -cp "$TOMCAT/lib/servlet-api.jar:$TOMCAT/lib/jsp-api.jar" $(find src/main/java -name '*.java')
```

| # | 操作 | 期望 |
|---|---|---|
| 1 | 先造点数据：`staff1` 出品 珍珠奶茶×3；`store2` 那边也造一条（`boss` 代录或直接 SQL 插 `sale`） | `sale` 有今天的数据 |
| 2 | `boss` → `/secure/reportDaily` | 营业额=全司合计，杯数=合计，客单价=金额/杯数（0 杯时 ¥0） |
| 3 | `region` → `/secure/reportDaily` | 本区（两店）合计 |
| 4 | `store1` → `/secure/reportDaily` | 本店合计 |
| 5 | `staff1` → `/secure/reportDaily` | 只有本人（`staff_id=5`）的合计 |
| 6 | 商品排行 | 每个商品一行：杯数降序，金额 = 数量×售价 合计 |
| 7 | 无数据时 | 商品排行显示「今日暂无销售」；KPI 显示 ¥0 / 0 / ¥0 |
| 8 | `staff1` 手输 `/secure/reportDaily?storeId=2` | 还是只看本人（参数被忽略） |

> 验证后清数据：`DELETE FROM sale;`

---

## 6. 提交

```bash
git add docs/CONTRACT.md docs/B-D5开发指南.md \
        src/main/java/com/mixue/bean/ProductRank.java \
        src/main/java/com/mixue/dao/ReportDao.java \
        src/main/java/com/mixue/service/ReportService.java \
        src/main/java/com/mixue/servlet/ReportServlet.java \
        src/main/webapp/secure/reportDaily.jsp
git commit -m "feat(report): 日报与驾驶舱报表（ReportDao/ReportService/ReportServlet）"
git push
```

---

## 7. 今天结束时应满足

- `ReportDao` 5 个方法全实现；`ReportService` 全静态，5 个方法可从 A 的 dashboard 调用
- `/secure/reportDaily` 四种角色看到四种口径
- 报表 SQL 的 `CURDATE()` 口径、`COALESCE`、`LEFT JOIN ON`、`ONLY_FULL_GROUP_BY` 都处理了
- 没碰 A 的 `dashboard.jsp`（D6 再动）
- D6 预告：A 的驾驶舱接 `ReportService`（A 做）；B 做 `saleList` 的样式统一 + 我的记录 + D2 三个 JSP 改公共片段
