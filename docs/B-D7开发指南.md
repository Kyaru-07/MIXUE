# B 方 D7 开发指南（12/21）：造数 + 8 条越权测试 + 18 张截图

> 读者：B（李文欣）。分支 `feat/stock`。**开工先 `git fetch origin && git rebase origin/main`**（A 今天也在做越权测试和造数，两边对上同一套数据）。
> 今天不写功能代码：**造数据 → 走一遍 8 条越权测试 → 截图**。产出是 `docs/demo/` 下的截图和一份测试记录（报告第四章用）。

---

## 0. 固定演示数据（一次造好，别天天重来）

种子数据已经含：2 家店（1 光谷 / 2 街道口，华中一区）、6 个账号（boss/region/store1/store2/staff1/staff2，密码 `123456`）、6 种原料、4 个商品、12 条库存。

**还缺的（今天补）**：今日销售流水（`sale`）——驾驶舱/日报要用今天的数。可以手工走一遍界面造，也可以直接用 SQL：

```sql
-- 2026-12-21 口径下：今天的光谷店 3 笔、街道口店 2 笔
USE mixue;
INSERT INTO sale (store_id, product_id, qty, amount, staff_id) VALUES
 (1, 1, 3, 24.00, 5),   -- staff1 出品 珍珠奶茶×3
 (1, 3, 2,  8.00, 5),   -- staff1 柠檬水×2
 (1, 4, 1,  6.00, 6),   -- staff2 圣代×1
 (2, 2, 2, 16.00, 6),   -- staff2 波霸奶茶×2
 (2, 1, 1,  8.00, 5);   -- staff1 珍珠奶茶×1
```

（若不想写 SQL，就用 `staff1` 登录 → `/secure/saleAdd` 点 3 次、`staff2` 点 2 次，效果一样，而且顺手截「出品成功」图。）

**注意**：别把 `stock`/`stock_log` 弄乱。如果需要演示「入库成功」，就 `store1` → `/secure/stockIn` 入库糖浆 6，然后**截图后不要清理**（留着演示流水）；但越权测试里的数据检查以 `stock`/`stock_log` 为准，别互相污染。

---

## 1. 8 条越权测试（按前期分析 2.6，答辩现场也照这个点）

| # | 操作 | 期望 | 谁做 |
|---|---|---|---|
| 1 | `staff1` 登录 → 看首页卡片 | 只有 3 张左右的卡片（库存查看/出品录入/销售流水/日报/改密），**没有**员工、门店、原料、商品、入库、调整 | A 的 `home.jsp` + `MenuItem` |
| 2 | `staff1` 手输 `/secure/employeeList` | 403 页「无权访问该功能」 | A 的 `AuthFilter`（EMP_EDIT） |
| 3 | `staff1` 手输 `/secure/reportDaily?storeId=2` | 200 但**只回本人**（`staff_id=5`）的数据；页面参数无效 | B 的 `ReportServlet` + `ReportDao` |
| 4 | `store1` 登录 → `/secure/stockList`，把 URL 或表单里的 `storeId` 改成 2 | 列表仍只有光谷店（`Scope.STORE` 从 session 来，SQL 里 `s.id=?` 绑的是登录人） | B 的 `StockDao.scopeSql` |
| 5 | `region` 访问外区门店（比如 `?storeId=99` 或外区的 id） | 列表仍只本区（`s.region='华中一区'`） | B 的 `StockDao` / `ReportDao` |
| 6 | 未登录访问 `/secure/stockList` | 302 → `login.jsp?from=...`；登录后回到原地址 | A 的 `LoginFilter` |
| 7 | `store1` 试图 `POST /secure/storeEdit`（门店保存） | 403（店长没有 `STORE_EDIT`） | A 的 `AuthFilter` |
| 8 | `staff1` 出品时把表单里的 `amount` 改成 `9999` 再提交 | 落库金额仍是 `qty × 商品售价`（服务端重算） | B 的 `SaleService.create` |

### 还值得顺手测的 B 侧越权（写进报告更稳）

| # | 操作 | 期望 |
|---|---|---|
| B1 | `store1`（店长）POST `/secure/material/list` 保存原料 | 403（店长只读，`MaterialServlet.canWrite`） |
| B2 | `region` GET `/secure/product/edit` | 403（只有老板可写） |
| B3 | `staff1` GET `/secure/stockIn` | 403（无 STOCK_IN） |
| B4 | `staff1` GET `/secure/stockAdjust` | 403（无 STOCK_ADJUST） |
| B5 | `store1` 在 `/secure/stockIn` 表单里改 `storeId=2` 提交 | 仍只加本店（`resolveStore` 忽略页面值） |
| B6 | `store1` 在 `/secure/saleAdd` 表单里改 `storeId=2` 提交 | 仍记本店 |
| B7 | `staff2` 出品 → `staff1` 看 `/secure/saleList` | `staff1` 看不到 `staff2` 的记录（SELF） |
| B8 | `staff1` 手输 `/secure/saleList` 看别人 | 只有自己的 |

**截图**（给报告第四章配图）：每条 403 页面截 1 张（2/3/7/B1/B2/B3/B4 可合成一张拼图或各 1 张）。

---

## 2. 18 张配图清单（前期分析 11 节）

| # | 图 | 怎么截 |
|---|---|---|
| 1 | 老板驾驶舱 | `boss` 登录 |
| 2 | 区域经理驾驶舱 | `region` 登录（排行只有本区） |
| 3 | 店长业务选择页 | `store1` 登录（`home.jsp`） |
| 4 | 店员业务选择页 | `staff1` 登录（卡片少） |
| 5 | 越权 403 | `staff1` 访问 `/secure/employeeList` |
| 6 | 越权数据范围 | `store1` 在库存页看不到街道口店；`region` 看不到外区 |
| 7 | 建号链 1 | `boss` → 门店/员工页 |
| 8 | 建号链 2 | `store1` → 新建店员（`employeeEdit`） |
| 9 | 入库成功 | `store1` 入库糖浆 6 后 `/secure/stockList`（流水有 `IN`） |
| 10 | 入库回滚 | 造一个失败的入库（如 `materialId=999`），页面红字提示、`stock`/`stock_log` 没变 |
| 11 | 库存预警 | 库存页糖浆 4.00 红字「低于预警」 |
| 12 | 出品成功 | `staff1` 出品后 `/secure/saleList` 有 `qty=3, amount=24.00` |
| 13 | 日报-老板 | `boss` `/secure/reportDaily` |
| 14 | 日报-区域 | `region` `/secure/reportDaily` |
| 15 | 日报-店长 | `store1` `/secure/reportDaily` |
| 16 | 日报-店员 | `staff1` `/secure/reportDaily`（本人） |
| 17 | 数据库表结构 | `SHOW TABLES; DESC stock;` 截图 或 DBeaver 表列 |
| 18 | `mixue.sql` 片段 | 打开 `sql/mixue.sql` 截「7 张表 + 种子数据」 |

截图存 `docs/demo/01-boss-dashboard.png` … `18-mixue-sql.png`（英文小写，编号打头，方便报告引用）。

---

## 3. 测试记录模板（放 `docs/D7-测试记录.md`）

```markdown
## 越权测试（8 条，12/21）
| # | 操作 | 结果 | 截图 |
|---|---|---|---|
| 1 | staff1 首页卡片 | 通过 | 04 |
...
```

把「通过/失败 + 原因 + 谁修的」写一行一条，比口头说「都测过了」有用；如果发现 B 侧 bug 就当场改（`StockDao`/`SaleService`/`ReportServlet` 都是 B 的，改完 `git push`）；发现 A 侧 bug（`AuthFilter`/`MenuItem`/`dashboard.jsp`）**不要动 A 的文件**，记录并在群里 @A。

---

## 4. 提交

```bash
git add docs/demo docs/D7-测试记录.md
git commit -m "docs: D7 越权测试记录与 18 张配图"
git push
```

（截图是二进制，直接 add 没问题；如果不想进 Git，就只提交 `D7-测试记录.md`，图片放本地给报告用。）

---

## 5. 今天结束时应满足

- 8 条（+ B 侧 8 条）越权测试全部按期望通过，记录成文
- 18 张截图齐了，命名规范
- 演示用的数据在库里：今日 `sale` 有 5 条、`stock_log` 有入库/调整记录、糖浆处于预警状态
- 明天（D8）：报告第四章 + 代码附录 + `web3.zip`
