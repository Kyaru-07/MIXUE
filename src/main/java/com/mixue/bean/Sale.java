package com.mixue.bean;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Sale {
	private int id;
	private int storeId;
	private int productId;
	private int qty;
	private BigDecimal amount;
	private int staffId;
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
	public int getProduct_id() {
		return productId;
	}
	public void setProduct_id(int product_id) {
		this.productId = product_id;
	}
	public int getQty() {
		return qty;
	}
	public void setQty(int qty) {
		this.qty = qty;
	}
	public BigDecimal getAmount() {
		return amount;
	}
	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}
	public int getStaff_id() {
		return staffId;
	}
	public void setStaff_id(int staff_id) {
		this.staffId = staff_id;
	}
	public LocalDateTime getCreated_at() {
		return createdAt;
	}
	public void setCreated_at(LocalDateTime created_at) {
		this.createdAt = created_at;
	}
	
	
}
