package com.mixue.bean;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class StockLog {
	private int id;
	private int storeId;
	private int materialId;
	private BigDecimal change_qty;
	private String type;
	private int refId;
	private int operatorId;
	private String remark;
	private LocalDateTime createdAt;
	
	public int getId() {
		return id;
	}
	public void setId(int id) {
		this.id = id;
	}
	public int getStore_id() {
		return storeId;
	}
	public void setStore_id(int store_id) {
		this.storeId = store_id;
	}
	public int getMaterial_id() {
		return materialId;
	}
	public void setMaterial_id(int material_id) {
		this.materialId = material_id;
	}
	public BigDecimal getChange_qty() {
		return change_qty;
	}
	public void setChange_qty(BigDecimal change_qty) {
		this.change_qty = change_qty;
	}
	public String getType() {
		return type;
	}
	public void setType(String type) {
		this.type = type;
	}
	public int getRef_id() {
		return refId;
	}
	public void setRef_id(int ref_id) {
		this.refId = ref_id;
	}
	public int getOperator_id() {
		return operatorId;
	}
	public void setOperator_id(int operator_id) {
		this.operatorId = operator_id;
	}
	public String getRemark() {
		return remark;
	}
	public void setRemark(String remark) {
		this.remark = remark;
	}
	public LocalDateTime getCreated_at() {
		return createdAt;
	}
	public void setCreated_at(LocalDateTime created_at) {
		this.createdAt = created_at;
	}
	
	
}
