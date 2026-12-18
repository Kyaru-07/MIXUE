package com.mixue.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Product;
import com.mixue.bean.Sale;
import com.mixue.bean.Scope;
import com.mixue.dao.DBUtil;
import com.mixue.dao.SaleDao;

public class SaleService {
	private final SaleDao dao = new SaleDao();
    private final ProductService productService = new ProductService();

    public List<Sale> list(Scope scope, Integer storeId, String region, Integer staffId) throws SQLException {
        return dao.listByScope(scope, storeId, region, staffId);
    }
	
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

        try (Connection conn = DBUtil.getConnection()) {
            dao.insert(conn, sale);
        }
        return null;
    }
    
}
