<template>
	<view class="container">
		<uni-forms ref="ref_form" :model-value="goods">
			<uni-forms-item label="名称" name="name" required>
				<uni-easyinput class="uni-mt-5" suffixIcon="search" v-model="goods.name" placeholder="请输入货品名称"
					@iconClick="searchGoods"></uni-easyinput>
			</uni-forms-item>
			<uni-forms-item label="规格">
				<uni-easyinput class="uni-mt-5" v-model="goods.spec" placeholder="请输入货品规格"></uni-easyinput>
			</uni-forms-item>
			<uni-forms-item label="单位" name="unit_base" required>
				<uni-easyinput class="uni-mt-5" v-model="goods.unit_base" placeholder="请输入货品单位"></uni-easyinput>
			</uni-forms-item>
			<uni-forms-item label="类别" required name="goodsTypeId">
				<uni-data-picker 
				placeholder="请选择类别"
				popup-title="请选择"
				:localdata="list_goodstype"
				@change="onGoodsTypeChange"
				v-model="goods.goodsTypeId"
				  >
				</uni-data-picker>
			</uni-forms-item>




			<uni-forms-item label="供应商" name="supplierName">
				<uni-easyinput class="uni-mt-5" suffixIcon="search" @iconClick="searchSupplier"
					v-model="goods.supplierName" placeholder="请输入供应商"></uni-easyinput>
			</uni-forms-item>
			<uni-forms-item label="价格" name="price">
				<uni-easyinput class="uni-mt-5" v-model="goods.price" placeholder="请输入货品价格"></uni-easyinput>
			</uni-forms-item>
			<!-- 	<uni-forms-item label="日配" class="uni-mt-5">
				<uni-data-checkbox v-model="goods.daycare" :localdata="daycares" />
			</uni-forms-item> -->
		</uni-forms>
		<button class="btn-submit" style="background-color: #4f6c7a;" @click="submit()">提交</button>



		<uni-popup ref="ref_popup" background-color="#fff">
			<view class="supplier-item" v-for="item in list_suppliers" :key="item.id" @click="setSupplier(item)">
				{{item.supplierName}}
			</view>

		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onReady
	} from "@dcloudio/uni-app"
	import {
		onMounted,
		ref
	} from "vue"
	import {
		useUserStore
	} from "@/stores/user";

	const userinfo = useUserStore().userinfo
	const ref_form = ref()
	const ref_popup = ref()
	const list_suppliers = ref([])
	const goods = ref({})
	// const daycares = [{
	// 	text: '是',
	// 	value: true
	// }, {
	// 	text: '否',
	// 	value: false
	// }]
	const rules = {
		name: {
			rules: [{
				required: true,
				errorMessage: "名称属于必填项"
			}]
		},
		unit_base: {
			rules: [{
				required: true,
				errorMessage: "单位属于必填项"
			}]
		},
		goodsTypeId: {
			rules: [{
				required: true,
				errorMessage: "类别属于必填项"
			}]
		},
		price: {
			rules: [{

				trigger: 'blur',
				required: false
			}, {
				validateFunction: function(rule, value, data, callback) {
					if (goods.value.price && isNaN(parseFloat(goods.value.price))) {
						callback('价格必须是数字')
					}

					return true
				}
			}]
		},
		supplierName: {
			rules: [{

				trigger: 'blur',
				required: false
			}, {
				validateFunction: function(rule, value, data, callback) {
					if (goods.value.supplierName && !goods.value.supplierId) {
						callback('请先搜索供应商')
					}
					return true
				}
			}]
		},
	}
	onReady(() => {
		ref_form.value.setRules(rules)
	})
	const setSupplier = (supplier) => {
		goods.value.supplierName = supplier.supplierName
		goods.value.supplierId = supplier.id
		ref_popup.value.close()
	}
	const goodsTypePath = ref('')
	const onGoodsTypeChange = e => {
		let list_types = e.detail.value 
		console.log(list_types)
	    goodsTypePath.value = 	list_types.map(item => item.value).join(",")
	
	}
	
	const searchGoods = () => {
		if (goods.value.name) {
			uni.$http.get('xcx/info/goods/queryGoods', {
				goodsName: goods.value.name,
				enterpriseId: userinfo.enterpriseId
			}).then(res => {
				if (res.data.data.length == 0) {
					uni.$showMsg('此货品名称可用')
				} else {
					uni.$showMsg('已有此货品不允许重复创建')
				}
			})
		} else {
			uni.$showMsg('请先输入货品名称')
		}
	}
	const searchSupplier = () => {
		if (goods.value.supplierName) {
			uni.$http.get('xcx/info/goods/querySuppliersDim', {
				supplierName: goods.value.supplierName,
				enterpriseId: userinfo.enterpriseId
			}).then(res => {
				if (res.data.data.length == 0) {
					uni.$showMsg('无此供应商，请重新选择')
				} else {
					list_suppliers.value = res.data.data
					ref_popup.value.open('center')
				}
			})
		} else {
			uni.$showMsg('请先输入供应商名称')
		}
	}
	const submit = () => {

		ref_form.value.validate().then(res => {
			goods.value.enterpriseId = userinfo.enterpriseId
			goods.value.createBy = userinfo.nickname
			goods.value.goodsTypePath = goodsTypePath.value
			uni.$http.post('xcx/info/goods/addGoods?uid=' + userinfo.uid, goods.value).then(res => {
				if (res.data.code == 200) {
					goods.value.name = ""
					goods.value.spec = ""
					goods.value.supplierName = ""
					goods.value.supplierId = ""
					goods.value.price = ""
					goods.value.unit_base = ""
				
					// goods.value.goodsTypeId =""
					uni.$showMsg('添加成功')
				} else {
					uni.$showMsg(res.data.msg)
				}
			})
			console.log(goods.value)
		})
	}
	
onMounted(()=>{
	onSearchGoodsType()
})
const list_goodstype = ref([])
const onSearchGoodsType = ()=>{
	//获取类别
	uni.$http.get("xcx/info/goodstype/list",{enterpriseId: userinfo.enterpriseId}).then(res =>{
		if(res.data.code == 200){
			let json_types = JSON.stringify(res.data.data)
			.replaceAll("name","text")
			.replaceAll("id","value")
			.replaceAll("list_sub","children")
			list_goodstype.value = JSON.parse(json_types)
		}
	})
}
</script>

<style lang="scss">
	.container {
		padding: 4px 8px;

		.btn-submit {
			position: fixed;
			bottom: 8px;
			width: 100vh;
			color: white;
			left: 50%;
			transform: translateX(-50%);
		}

		.supplier-item {
			min-width: 60vw;
			font-size: 13px;
			padding: 4px 8px;

			&:active {
				background-color: lightgray;
			}
		}
	}
</style>