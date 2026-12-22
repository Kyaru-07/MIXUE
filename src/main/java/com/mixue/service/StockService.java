package com.mixue.service;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import com.mixue.bean.Scope;
import com.mixue.bean.StockLog;
import com.mixue.bean.StockView;
import com.mixue.dao.DBUtil;
import com.mixue.dao.MaterialDao;
import com.mixue.dao.StockDao;
import com.mixue.dao.SupplierDao;

public class StockService {
	private final StockDao dao = new StockDao();
	private final MaterialDao materialDao = new MaterialDao();
	private final SupplierDao supplierDao = new SupplierDao();
	public List<StockView> list(Scope scope, Integer storeId, String region) throws SQLException {
		return dao.listByScope(scope, storeId, region);
	}
	public List<StockView> list(Scope scope, Integer storeId, String region, Integer filterStore) throws SQLException {
		return dao.listByScope(scope, storeId, region, filterStore, null);
	}
	/** 库存管理页筛选：filterRegion 仅 ALL 范围生效 */
	public List<StockView> list(Scope scope, Integer storeId, String region, Integer filterStore, String filterRegion) throws SQLException {
		return dao.listByScope(scope, storeId, region, filterStore, filterRegion);
	}
	public List<StockLog> logs(Scope scope, Integer storeId, String region, int limit) throws SQLException{
		return dao.listLogs(scope, storeId, region, limit, null, null);
	}
	public List<StockLog> logs(Scope scope, Integer storeId, String region, int limit, Integer filterStore) throws SQLException{
		return dao.listLogs(scope, storeId, region, limit, filterStore, null);
	}
	public List<StockLog> logs(Scope scope, Integer storeId, String region, int limit, Integer filterStore, String filterRegion) throws SQLException{
		return dao.listLogs(scope, storeId, region, limit, filterStore, filterRegion);
	}
	
	public String stockIn(int storeId, int materialId, int supplierId, BigDecimal qty, int operatorId, String  remark) throws SQLException{
		if(storeId <= 0) {
			return "storeId|没有可用的门店";
		}
		if(materialId <= 0 || materialDao.findById(materialId) == null) {
			return "materialId|请选择原料";
		}
		if(supplierId <= 0 || supplierDao.findById(supplierId) == null) {
			return "supplierId|请选择供应商";
		}
		if(qty == null || qty.compareTo(BigDecimal.ZERO) <= 0) {
			return "qty|入库数量必须大于0";
		}
		Connection conn = DBUtil.getConnection();
		try {
			conn.setAutoCommit(false);
			dao.addQty(conn, storeId, materialId, qty);

			StockLog log = new StockLog();
			log.setStoreId(storeId);
			log.setMaterialId(materialId);
			log.setChangeQty(qty);
			log.setType("IN");
			log.setSupplierId(supplierId);
			log.setRefId(null);
			log.setOperatorId(operatorId);
			log.setRemark(remark == null || remark.isBlank() ? "入库" : remark.trim());
			dao.insertLog(conn, log);
			
			conn.commit();
			return null;
		}catch (SQLException e) {
			conn.rollback();
			throw e;
		} finally {
			conn.setAutoCommit(true);
			conn.close();
		}
	}
	
	/**
     * 库存调整（盘点/报损）：填「实际数量」→ 差额 = 实际 - 系统。
     * 校验失败返回 "字段|提示"，成功返回 null。
     * 事务：setQty → insertLog(ADJUST, changeQty=差额, remark=盘点/报损) → commit。
     */
	public String adjust(int storeId, int materialId, BigDecimal actualQty, int operatorId, String remark)
            throws SQLException {
        if (storeId <= 0) {
            return "storeId|没有可用的门店";
        }
        if (materialId <= 0 || materialDao.findById(materialId) == null) {
            return "materialId|请选择原料";
        }
        if (actualQty == null || actualQty.compareTo(BigDecimal.ZERO) < 0) {
            return "actualQty|实际数量不能为负数";
        }
        Connection conn = DBUtil.getConnection();
        try {
            conn.setAutoCommit(false);
            StockView before = dao.findByStoreAndMaterial(conn, storeId, materialId);
            if (before == null) {
                conn.rollback();
                return "materialId|本店没有该原料的库存记录";
            }
            BigDecimal diff = actualQty.subtract(before.getQty());
            dao.setQty(conn, storeId, materialId, actualQty);

            StockLog log = new StockLog();
            log.setStoreId(storeId);
            log.setMaterialId(materialId);
            log.setChangeQty(diff);
            log.setType("ADJUST");
            log.setRefId(null);
            log.setOperatorId(operatorId);
            log.setRemark(remark == null || remark.isBlank() ? "盘点调整" : remark.trim());
            dao.insertLog(conn, log);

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
