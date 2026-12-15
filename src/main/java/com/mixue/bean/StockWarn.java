package com.mixue.bean;

import java.math.BigDecimal;

public class StockWarn {
	private int storeId;
	private String storeName;
	private int materialId;
	private String materialName;
	private String unit;
	private BigDecimal qty;
	private BigDecimal warnQty;
	
	public int getStoreId() {
		return storeId;
	}
	public void setStoreId(int storeId) {
		this.storeId = storeId;
	}
	public String getStoreName() {
		return storeName;
	}
	public void setStoreName(String storeName) {
		this.storeName = storeName;
	}
	public int getMaterialId() {
		return materialId;
	}
	public void setMaterialId(int materialId) {
		this.materialId = materialId;
	}
	public String getMaterialName() {
		return materialName;
	}
	public void setMaterialName(String materialName) {
		this.materialName = materialName;
	}
	public String getUnit() {
		return unit;
	}
	public void setUnit(String unit) {
		this.unit = unit;
	}
	public BigDecimal getQty() {
		return qty;
	}
	public void setQty(BigDecimal qty) {
		this.qty = qty;
	}
	public BigDecimal getWarnQty() {
		return warnQty;
	}
	public void setWarnQty(BigDecimal warnQty) {
		this.warnQty = warnQty;
	}
	
	
}
