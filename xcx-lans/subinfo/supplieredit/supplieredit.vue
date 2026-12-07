<template>
	<view class="container">
		<view class="form-container">
			<!-- 基础表单校验 -->
			<uni-forms ref="ref_form" :rules="rules" :modelValue="supplier">
				<uni-forms-item label="名称" required name="supplierName">
					<uni-easyinput v-model="supplier.supplierName" placeholder="请输入供应商名称" />
				</uni-forms-item>
				<uni-forms-item label="账号"  name="account">
					<uni-easyinput v-model="supplier.account" placeholder="请输入供应商账号" />
				</uni-forms-item>
				<uni-forms-item label="密码"  name="password">
					<uni-easyinput v-model="supplier.password" placeholder="请输入密码" />
				</uni-forms-item>
			</uni-forms>
		</view>
		<button  class="btn-submit" style="background-color: #4f6c7a;" @click="submit()">提交</button>
	</view>
</template>

<script setup>
	import {
		onLoad
	} from "@dcloudio/uni-app"
	import {
		ref
	} from "vue"
	import { useUserStore } from "@/stores/user";
	import{SupplierType} from "@/utils/commonutils"
	
	
	const userinfo = useUserStore().userinfo
	const supplierId = ref(0)
	const supplierName = ref("")
	const supplier = ref({})
	const ref_form = ref()
	const rules = {
		supplierName: {
			rules: [{
				required: true,
				errorMessage: '供应商名称不能为空'
			}]
		}
		
	}
	onLoad((options) => {
		supplierId.value = options.supplierId
		supplierName.value = options.supplierName
		if (supplierId.value) {
			onSearchSupplier()
		} else {
			supplierName.value = "新增供应商"
		}
		uni.setNavigationBarTitle({
			title: supplierName.value
		})
	})
	const onSearchSupplier = async() => {
       const {data} = await uni.$http.get('xcx/info/supplier/querySupplierById?supplierId='+supplierId.value)
	   if(data.code == 200){
		   supplier.value = data.data
	   }
	}
	const submit = ()=>{
		ref_form.value.validate().then(res =>{
			
			supplier.value.enterpriseId = userinfo.enterpriseId
			supplier.value.type = SupplierType.NORMAL
			let url = 'xcx/info/supplier/editSupplier?mdId='+userinfo.mdId
			uni.$http.post(url,supplier.value).then(res=>{
				console.log(res)
				if(res.data.code == 200){
					uni.$showMsg('操作成功！')
					uni.navigateBack()
				}else{
					uni.$showMsg(res.data.msg)
				}
			}).catch(error =>{
				uni.$showMsg(error)
			})
		})
	}
</script>

<style lang="scss">
.container{
	padding: 10px 20px;
	height: 100vh;
	.form-container{
           
	}
	.btn-submit{
		position: fixed;
		bottom: 8px;
		width: 100vh;
		color: white;
		left: 50%;
		transform: translateX(-50%);
	}
}
</style>