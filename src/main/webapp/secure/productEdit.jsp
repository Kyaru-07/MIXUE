<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib prefix="c" uri="jakarta.tags.core"%>
<c:set var="ctx" value="${pageContext.request.contextPath}" />
<!DOCTYPE html>
<html>
<head>
<meta charset="UTF-8">
<title>${empty product.id?'新增商品':'编辑商品'} - 蜜雪冰城门店运营管理系统</title>
<link rel="stylesheet" href="${ctx}/css/style.css">
</head>
<body>
<%@ include file="/common/header.jspf" %>
<%@ include file="/common/nav.jspf" %>
<div class="card">
    <h1>${empty product.id?'新增商品':'编辑商品'}</h1>
    <p class="sub">修改后点击保存返回商品列表</p>

    <div class="msg error">${not empty message and empty errorField ? message : ''}</div>

    <form method="post" action="${ctx}/secure/product/edit" novalidate>
        <input type="hidden" name="id" value="${product.id}">
        <div class="row">
            <label for="name">名称</label>
            <input id="name" name="name" value="${product.name}">
            <span class="hint ${errorField=='name'?'error':''}">${errorField=='name'?message:''}</span>
        </div>
        <div class="row">
            <label for="price">售价</label>
            <input id="price" name="price" value="${product.price}">
            <span class="hint ${errorField=='price'?'error':''}">${errorField=='price'?message:''}</span>
        </div>

        <div class="row">
            <label>配方</label>
            <span class="hint ${errorField=='recipes'?'error':''}" id="recipeHint">${errorField=='recipes'?message:'必填：至少一条原料与每份用量'}</span>
        </div>
        <div id="recipeRows">
            <c:forEach var="r" items="${recipes}">
                <div class="row recipe-row">
                    <label>原料</label>
                    <select name="recipeMaterialId">
                        <option value="">请选择原料</option>
                        <c:forEach var="m" items="${materials}">
                            <option value="${m.id}" ${m.id == r.materialId ? 'selected' : ''}>${m.name}（${m.unit}）</option>
                        </c:forEach>
                    </select>
                    <input type="text" name="recipeQty" value="${r.qtyPerUnit}" placeholder="每份用量">
                    <button type="button" class="btn btn-secondary" onclick="removeRecipeRow(this)">删除</button>
                </div>
            </c:forEach>
        </div>
        <div class="actions">
            <button type="button" class="btn btn-secondary" onclick="addRecipeRow()">添加原料</button>
        </div>

        <div class="row">
            <label for="status">状态</label>
            <input id="status" name="status" type="checkbox" value="1" ${empty product or product.status==1?'checked':''}>
            <span class="hint">勾选为上架</span>
        </div>
        <div class="actions">
            <button class="btn" type="submit">保存</button>
            <a class="btn btn-secondary" href="${ctx}/secure/product/list">取消</a>
        </div>
    </form>

    <template id="recipeTemplate">
        <div class="row recipe-row">
            <label>原料</label>
            <select name="recipeMaterialId">
                <option value="">请选择原料</option>
                <c:forEach var="m" items="${materials}">
                    <option value="${m.id}">${m.name}（${m.unit}）</option>
                </c:forEach>
            </select>
            <input type="text" name="recipeQty" value="" placeholder="每份用量">
            <button type="button" class="btn btn-secondary" onclick="removeRecipeRow(this)">删除</button>
        </div>
    </template>
</div>
<script type="text/javascript">
function addRecipeRow() {
    var tpl = document.getElementById('recipeTemplate');
    var node = tpl.content.firstElementChild.cloneNode(true);
    document.getElementById('recipeRows').appendChild(node);
}
function removeRecipeRow(btn) {
    btn.parentElement.remove();
}
function setRecipeError(msg) {
    var h = document.getElementById('recipeHint');
    if (h) {
        h.textContent = msg;
        h.classList.add('error');
    }
}
document.querySelector('form').addEventListener('submit', function (e) {
    var rows = document.querySelectorAll('#recipeRows .recipe-row');
    if (rows.length === 0) {
        setRecipeError('必须至少配置一条配方（原料 + 每份用量）');
        e.preventDefault();
        return;
    }
    for (var i = 0; i < rows.length; i++) {
        var sel = rows[i].querySelector('select[name="recipeMaterialId"]');
        var qty = rows[i].querySelector('input[name="recipeQty"]');
        if (!sel || !sel.value) {
            setRecipeError('请选择配方中的原料');
            e.preventDefault();
            return;
        }
        if (!qty || !qty.value || Number(qty.value) <= 0) {
            setRecipeError('配方用量必须大于 0');
            e.preventDefault();
            return;
        }
    }
});
</script>
<%@ include file="/common/footer.jspf" %>
</body>
</html>
