(function(){
	var role=document.querySelector('select[name="role"]');
	var rowStore=document.getElementById('rowStore');
	var rowRegion=document.getElementById('rowRegion');
	if(!role||!rowStore||!rowRegion){
		return;
	}
	var storeSel=rowStore.querySelector('select');
	var regionInp=rowRegion.querySelector('input');
	
	function refresh(){
		var r=role.value;
		var showStore=(r==='STORE');
		var showRegion=(r==='REGION');
		
		rowStore.style.display=showStore?'':'none';
		rowRegion.style.display=showRegion?'':'none';
		storeSel.disabled=!showStore;
		regionInp.disabled=!showRegion;
	}
	role.addEventListener('change',refresh);
	refresh();

	/* 用户名失焦时 AJAX 查重（新增时；编辑时用户名只读不查） */
	var uname=document.querySelector('form input[name="username"]');
	if(uname&&!uname.readOnly){
		var idInput=document.querySelector('form input[name="id"]');
		var excludeId=idInput&&idInput.value&&idInput.value!=='0'?idInput.value:'';
		uname.addEventListener('blur',function(){
			var v=uname.value.trim();
			var hint=document.getElementById('usernameHint');
			if(!v||!hint){
				return;
			}
			var url=uname.form.action.replace(/employeeEdit.*$/,'checkUsername')
				+'?username='+encodeURIComponent(v)
				+(excludeId?'&id='+encodeURIComponent(excludeId):'');
			fetch(url).then(function(r){return r.text();}).then(function(text){
				if(text==='ok'){
					return;
				}
				if(uname.value.trim()===v&&document.activeElement!==uname){
					hint.textContent=text;
					hint.classList.add('error');
				}
			}).catch(function(){/* 网络异常不打扰，提交时后端仍会判重 */});
		});
		uname.addEventListener('input',function(){
			var hint=document.getElementById('usernameHint');
			if(hint&&hint.classList.contains('error')){
				hint.textContent='';
				hint.classList.remove('error');
			}
		});
	}
})();