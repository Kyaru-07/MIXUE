# 业务模块契约（B 方维护，12/15 冻结，12/18 修订）

> 本文件是 A、B 双方对「接口」的唯一依据。**规则：D1 定下的签名与路径一般不改；若确需修订，必须写在本文件的「修订记录」里，并同步告知对方。**

## 1. Session 约定
- A 的 LoginServlet 登录成功后：`session.setAttribute(LoginFilter.LOGIN_USER, user)`，常量值 `"loginUser"`。
- B 的所有 Servlet 取当前用户：`User user = (User) req.getSession().getAttribute("loginUser");`（建议写 `LoginFilter.LOGIN_USER`）。
- 数据范围：`Scope scope = Scope.of(Role.of(user.getRole()));`

## 2. 路由与权限码（A 的 `AuthFilter.RULES` 已按此配置，前缀最长匹配）

| Servlet 路径 | 权限码 Perm | 说明 | 权限码下的 Servlet |
|---|---|---|---|
| /secure/material/list | MATERIAL_VIEW | 原料档案 | `MaterialServlet` |
| /secure/product/list | PRODUCT_VIEW | 商品档案、商品编辑页也在此前缀下 | `ProductServlet` |
| /secure/product/edit | PRODUCT_VIEW | 商品新增/编辑（仅 BOSS 可写，代码里判角色） | `ProductServlet` |
| /secure/stockList | STOCK_VIEW | 库存查询 + 最近流水 | `StockServlet` |
| /secure/stockIn | STOCK_IN | 入库（事务） | `StockServlet` |
| /secure/stockAdjust | STOCK_ADJUST | 库存调整/盘点（事务） | `StockServlet` |
| /secure/saleAdd | SALE_CREATE | 出品录入 | `SaleServlet` |
| /secure/saleList | SALE_CREATE | 销售流水 / 我的记录 | `SaleServlet` |
| /secure/reportDaily | REPORT_VIEW | 日报 | `ReportServlet` |

说明：A 的 `AuthFilter.RULES` 是前缀表（`/secure/stock`、`/secure/stockIn`、`/secure/stockAdjust`、`/secure/sale`、`/secure/report`），上表的路径全部命中最长前缀，**不要新增 `/secure/stock/list` 这类斜杠路径**（会只匹配到 `/secure/stock` → STOCK_VIEW，造成权限串位）。

## 3. 数据范围写法（所有 DAO 的 WHERE 条件统一用）

| Scope | SQL 片段 | 参数 |
|---|---|---|
| ALL | 无 | — |
| REGION | `AND s.region = ?` | user.region |
| STORE | `AND s.id = ?` | user.storeId |
| SELF | `AND x.staff_id = ?` | user.id（表里没有 staff_id 时按本店 storeId 处理，见备注） |

备注：
- `stock` / `stock_log` 没有 `staff_id`，SELF（店员）按「本店只读」处理，用 `AND s.id = ?` 绑 `user.getStoreId()`（前期分析 2.2：库存查询 ○本店只读）。
- `sale` / 报表有 `staff_id`，SELF 用 `AND x.staff_id = ?` 绑 `user.getId()`。
- 不要用 if 在 Java 里过滤查询结果，一定拼进 SQL。

## 4. 报表 DTO 与 ReportService（A 的驾驶舱依赖）

```java
public class Kpi { BigDecimal amount; int cups; BigDecimal avgPrice; }
public class StoreRank { int storeId; String storeName; String region; BigDecimal amount; int cups; }
public class StockWarn { int storeId; String storeName; int materialId; String materialName;
                         String unit; BigDecimal qty; BigDecimal warnQty; }
public class ProductRank { int productId; String productName; int cups; BigDecimal amount; }  // 日报用（D5 新增）
```

`ReportService`（`com.mixue.service.ReportService`，**全静态**，风格同 A 的 `StoreService`/`UserService`）：

```java
public static Kpi todaySummary(Scope scope, Integer storeId, String region) throws SQLException;         // 今日：营业额/杯数/客单价
public static List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit) throws SQLException;  // 今日门店排行
public static List<StockWarn> stockWarnings(Scope scope, Integer storeId, String region) throws SQLException;  // 库存预警
public static Kpi dailySummary(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException;  // 日报（含 SELF）
public static List<ProductRank> productRank(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException;
```

- 驾驶舱（A，D6 接入）只用前三个；日报页（B 的 `ReportServlet`）用后两个。
- 日期口径：`x.created_at >= CURDATE() AND x.created_at < CURDATE() + INTERVAL 1 DAY`（今天）。
- `avgPrice = amount / cups`，`cups == 0` 时返回 `BigDecimal.ZERO`。
- 调用方要 try/catch `SQLException`。

## 5. Bean 清单

| Bean | 字段 |
|---|---|
| Material | id, name, unit, unitPrice, warnQty, status（isEnabled()） |
| Product | id, name, price, status（isEnabled()） |
| Sale | id, storeId, productId, qty, amount, staffId, createdAt **+ 三个仅展示字段：productName, storeName, staffName（D4 修订，见修订记录）** |
| StockLog | id, storeId, materialId, changeQty, type, refId(Integer), operatorId, remark, createdAt **+ 两个仅展示字段：materialName, storeName（D3 修订，见修订记录）** |
| StockView | id, storeId, storeName, materialId, materialName, unit, qty, warnQty, unitPrice（isWarning()） |
| Kpi / StoreRank / StockWarn / ProductRank | 见第 4 节 |
| Store（A 提供） | id, code, name, region, address, phone, status；`StoreService.list(user, keyword)`、`StoreService.findById(id)`、`StoreService.storeNames()` |

## 6. 种子账号（以 sql/mixue.sql 为准）

boss / region / store1 / store2 / staff1 / staff2，明文密码均为 `123456`（sha256(salt+pw)）。

## 7. 修订记录

| 日期 | 修订 | 原因 |
|---|---|---|
| 12/15 | 初版（D1） | — |
| 12/16 | session key 改 `loginUser`；`StockLog.refId` 改 `Integer`；字段全驼峰 | 对齐 A 的 `LoginFilter.LOGIN_USER`；`stock_log.ref_id` 可空 |
| 12/17 | 库存/出品/日报路径改为 A 的 `AuthFilter` 前缀写法（`/secure/stockList`、`/secure/stockIn`、`/secure/stockAdjust`、`/secure/saleAdd`、`/secure/saleList`、`/secure/reportDaily`） | A 的 `AuthFilter.RULES` 是前缀匹配，`/secure/stock/in` 会串到 STOCK_VIEW 权限 |
| 12/17 | `StockLog` 增加 `materialName`、`storeName` 两个仅展示字段（`listLogs` 联表带出，`insertLog` 不写） | 流水表要显示原料名/店名，表里只有 id |
| 12/18 | `Sale` 增加 `productName`、`storeName`、`staffName` 三个仅展示字段（`listByScope` 联表带出，`insert` 不写） | 销售流水要显示商品名/店名/操作人姓名 |
| 12/18 | 新增 `ProductRank` DTO；`ReportService` 定为**全静态**、加 `dailySummary`/`productRank`、`stockWarnings` 加 `region` 参数 | 日报页需要本人（SELF）口径的商品排行；与 A 的 `StoreService` 风格一致 |
