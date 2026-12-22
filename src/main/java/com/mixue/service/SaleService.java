package com.mixue.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Product;
import com.mixue.bean.Recipe;
import com.mixue.bean.Sale;
import com.mixue.bean.Scope;
import com.mixue.bean.StockLog;
import com.mixue.dao.DBUtil;
import com.mixue.dao.RecipeDao;
import com.mixue.dao.SaleDao;
import com.mixue.dao.StockDao;

public class SaleService {
	private final SaleDao dao = new SaleDao();
    private final ProductService productService = new ProductService();
    private final RecipeDao recipeDao = new RecipeDao();
    private final StockDao stockDao = new StockDao();

    public List<Sale> list(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException {
        return dao.listByScope(scope, storeId, region, staffId);
    }
	
    /**
     * 出品：同一事务里写 sale、按配方扣库存、写 OUT 流水。
     * 任一原料库存不足 → 整单回滚（要么全扣要么不卖）。
     */
    public String create(int storeId, int productId, int qty, int staffId) throws SQLException {
        if (storeId <= 0) {
            return "storeId|请选择门店";
        }
        if (qty <= 0) {
            return "qty|数量必须大于 0";
        }
        Product p = productService.findById(productId);
        if (p == null || p.getStatus() != 1) {
            return "productId|请选择上架中的商品";
        }
        BigDecimal amount = p.getPrice().multiply(BigDecimal.valueOf(qty));

        Sale sale = new Sale();
        sale.setStoreId(storeId);
        sale.setProductId(productId);
        sale.setQty(qty);
        sale.setAmount(amount);
        sale.setStaffId(staffId);

        Connection conn = DBUtil.getConnection();
        try {
            conn.setAutoCommit(false);
            int saleId = dao.insert(conn, sale);

            List<Recipe> recipes = recipeDao.listByProduct(conn, productId);
            if (recipes.isEmpty()) {
                conn.rollback();
                return "productId|该商品还没有配置配方，无法出品";
            }
            for (Recipe r : recipes) {
                BigDecimal need = r.getQtyPerUnit().multiply(BigDecimal.valueOf(qty));
                if (!stockDao.deduct(conn, storeId, r.getMaterialId(), need)) {
                    conn.rollback();
                    return "productId|库存不足：" + r.getMaterialName();
                }
                StockLog log = new StockLog();
                log.setStoreId(storeId);
                log.setMaterialId(r.getMaterialId());
                log.setChangeQty(need.negate());
                log.setType("OUT");
                log.setRefId(saleId);
                log.setOperatorId(staffId);
                log.setRemark("出品扣料");
                stockDao.insertLog(conn, log);
            }
            conn.commit();
            return null;
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
            conn.close();
        }
    }
    
}
