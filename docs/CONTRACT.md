# 业务模块契约（B 方维护，12/15 冻结）

## 1. Session 约定
- A 的 LoginServlet 登录成功后：`session.setAttribute("loginUser", user)` (A 的 LoginFilter.LOGIN_USER)
- B 的所有 Servlet 取当前用户：`User user = (User) req.getSession().getAttribute("loginUser");`
- 数据范围：`Scope scope = Scope.of(Role.of(user.getRole()));`

## 2. 路由与权限码（A 的 AuthFilter 的 ROUTE_PERMS 照此配置）

| Servlet 路径 | 权限码 Perm | 说明 |
|---|---|---|
| /secure/material/list | MATERIAL_VIEW | 原料档案 |
| /secure/product/list | PRODUCT_VIEW | 商品档案 |
| /secure/stock/list | STOCK_VIEW | 库存查询 |
| /secure/stock/in | STOCK_IN | 入库 |
| /secure/stock/adjust | STOCK_ADJUST | 库存调整 |
| /secure/sale/add | SALE_CREATE | 出品录入 |
| /secure/sale/list | SALE_CREATE | 我的记录/销售流水 |
| /secure/report/daily | REPORT_VIEW | 日报 |

（只列你实际建的 Servlet，路径定死之后不准改。）

## 3. 数据范围写法（所有 DAO 的 WHERE 条件统一用）

| Scope | SQL 片段 | 参数 |
|---|---|---|
| ALL | 无 | — |
| REGION | `AND s.region = ?` | user.region |
| STORE | `AND s.id = ?` | user.storeId |
| SELF | `AND x.staff_id = ?` | user.id |

（`s` 是 store 表别名，`x` 是带操作人的表别名。不要用 if 在 Java 里过滤，一定拼进 SQL。）

## 4. 报表 DTO 与 ReportService（A 的驾驶舱依赖）

```java
public class Kpi { BigDecimal amount; int cups; BigDecimal avgPrice; }
public class StoreRank { int storeId; String storeName; String region; BigDecimal amount; int cups; }
public class StockWarn { int storeId; String storeName; int materialId; String materialName;
                         String unit; BigDecimal qty; BigDecimal warnQty; }

public interface ReportService {
    Kpi todaySummary(Scope scope, Integer storeId, String region);
    List<StoreRank> storeRank(Scope scope, Integer storeId, String region, int limit);
    List<StockWarn> stockWarnings(Scope scope, Integer storeId);
}