package com.mixue.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mixue.bean.Perm;
import com.mixue.bean.Role;
import com.mixue.bean.Store;
import com.mixue.bean.User;
import com.mixue.dao.StoreDao;

public class StoreService {

    public static List<Store> list(User user, String keyword) {
        Role role = Role.of(user == null ? null : user.getRole());
        String kw = keyword == null || keyword.trim().isEmpty() ? null : keyword.trim();
        if (role == Role.BOSS) {
            return StoreDao.search(kw, null);
        }
        if (role == Role.REGION) {
            return StoreDao.search(kw, user.getRegion());
        }
        return List.of();
    }

    public static Store get(User user, int id) {
        Role role = Role.of(user == null ? null : user.getRole());
        Store s = StoreDao.findById(id);
        if (s == null) {
            return null;
        }
        if (role == Role.BOSS) {
            return s;
        }
        if (role == Role.REGION && user.getRegion() != null
                && user.getRegion().equals(s.getRegion())) {
            return s;
        }
        return null;
    }

    /** 返回 null 表示成功，否则返回错误信息 */
    public static String save(User user, Store form) {
        Role role = Role.of(user == null ? null : user.getRole());
        if (role == null || !role.can(Perm.STORE_EDIT)) {
            return "当前角色没有门店维护权限";
        }
        form.setCode(trim(form.getCode()));
        form.setName(trim(form.getName()));
        form.setRegion(trim(form.getRegion()));
        form.setAddress(trim(form.getAddress()));
        form.setPhone(trim(form.getPhone()));
        if (form.getCode().isEmpty() || form.getName().isEmpty() || form.getRegion().isEmpty()) {
            return "门店编码、门店名称、所属区域不能为空";
        }
        if (form.getCode().length() > 20) {
            return "门店编码不能超过 20 个字符";
        }
        if (form.getName().length() > 50) {
            return "门店名称不能超过 50 个字符";
        }
        if (form.getAddress().length() > 120) {
            return "地址不能超过 120 个字符";
        }
        if (!form.getPhone().isEmpty() && !form.getPhone().matches("[0-9-]{5,20}")) {
            return "电话格式不正确";
        }
        if (form.getStatus() != 0) {
            form.setStatus(1);
        }

        if (role == Role.REGION) {
            form.setRegion(user.getRegion());
        }
        if (form.getId() > 0) {
            Store old = StoreDao.findById(form.getId());
            if (old == null) {
                return "门店不存在";
            }
            if (role == Role.REGION && !old.getRegion().equals(user.getRegion())) {
                return "只能修改本区域的门店";
            }
        }
        if (StoreDao.existsCode(form.getCode(), form.getId() > 0 ? form.getId() : null)) {
            return "门店编码已存在";
        }
        int n = form.getId() > 0 ? StoreDao.update(form) : StoreDao.insert(form);
        return n == 1 ? null : "保存失败，请重试";
    }

    public static Store findById(int id) {
    	return StoreDao.findById(id);
    }
    
    public static Map<Integer,String> storeNames(){
    	Map<Integer,String> m=new HashMap<>();
    	for(Store s:StoreDao.search(null, null)) {
    		m.put(s.getId(), s.getName());
    	}
    	return m;
    }
    
    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}