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
		var showStore=(r==='STORE'||r==='STAFF');
		var showRegion=(r==='REGION');
		
		rowStore.style.display=showStore?'':'none';
		rowRegion.style.display=showRegion?'':'none';
		storeSel.disabled=!showStore;
		regionInp.Disabled=!showRegion;
	}
	role.addEventListener('change',refresh);
	refresh();
})();