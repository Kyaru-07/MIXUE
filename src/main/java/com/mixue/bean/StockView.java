package com.mixue.bean;

import java.math.BigDecimal;

public class StockView {
	private int id;
	private int storeId;
	private int materialId;
	private String storeName;
	private String materialName;
	private String unit;
	private BigDecimal qty;
	private BigDecimal warnQty;
	private BigDecimal unitPrice;
	
	public int getId() {
		return id;
	}
	public void setId(int id) {
		this.id = id;
	}
	public int getStoreId() {
		return storeId;
	}
	public void setStoreId(int storeId) {
		this.storeId = storeId;
	}
	public int getMaterialId() {
		return materialId;
	}
	public void setMaterialId(int materialId) {
		this.materialId = materialId;
	}
	public String getStoreName() {
		return storeName;
	}
	public void setStoreName(String storeName) {
		this.storeName = storeName;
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
	public BigDecimal getUnitPrice() {
		return unitPrice;
	}
	public void setUnitPrice(BigDecimal unitPrice) {
		this.unitPrice = unitPrice;
	}
	
	public boolean isWarning() {
		return qty != null && warnQty != null && qty.compareTo(warnQty) < 0;
	}
	
}
