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

public class StockService {
	private final StockDao dao = new StockDao();
	private final MaterialDao materialDao = new MaterialDao();
	public List<StockView> list(Scope scope, Integer storeId, String region) throws SQLException {
		return dao.listByScope(scope, storeId, region);
	}
	public List<StockLog> logs(Scope scope, Integer storeId, String region, int limit) throws SQLException{
		return dao.listLogs(scope, storeId, region, limit);
	}
	
	public String stockIn(int storeId, int materialId, BigDecimal qty, int operatorId, String  remark) throws SQLException{
		if(storeId <= 0) {
			return "storeId|没有可用的门店";
		}
		if(materialId <= 0 || materialDao.findById(materialId) == null) {
			return "materialId|请选择原料";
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
}
