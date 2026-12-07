<template>
	<view class="container">
		<view class="item" v-for="(goods,index) in list_goods" :key="index">
			<uni-row>

				<uni-col :span="11">
					{{index+1}}.&ensp;{{goods.name}}
				</uni-col>

				<uni-col :span="6">
					{{goods.spec|| "无"}}
				</uni-col>
				<uni-col :span="2" :offset="1">
					{{goods.unit_base}}
				</uni-col>
				<uni-col :offset="1" :span="3">
					<picker @change="e => changeSupplier(e,goods)" :value="index_supplier" :range="list_suppliers_strs">
						<text class="btn">更换</text>
					</picker>
				</uni-col>
			</uni-row>
			<view v-if="goods.supplierId && goods.supplierId != supplierId"
				style="text-align: end;color: red;font-size: 10px;">
				({{goods.supplierName}})
			</view>
		</view>
	</view>
</template>

<script setup>
	import { onLoad } from "@dcloudio/uni-app"
	import { ref } from "vue"
	import { useUserStore } from "@/stores/user.js"
	const userinfo = useUserStore().userinfo
	const supplierId = ref(-1)
	const supplierName = ref("")

	onLoad((options) => {
		supplierId.value = options.supplierId
		supplierName.value = options.supplierName
		uni.setNavigationBarTitle({
			title: supplierName.value
		})
		onSearch()
		listMdSuppliers()
	})
	const list_goods = ref([])
	const list_suppliers = ref([])
	const list_suppliers_strs = ref([])
	const onSearch = async () => {
		const { data } = await uni.$http.get('xcx/info/supplier/listSupplierGoods', { supplierId: supplierId
				.value })
		list_goods.value = data.data
	}
	const listMdSuppliers = async () => {
		const { data } = await uni.$http.get("xcx/info/supplier/listMdSuppliers", { mdId: userinfo.mdId })
		if (data.code == 200) {
			list_suppliers.value = data.data
			list_suppliers_strs.value = data.data.map(item => item.supplierName)
		}
	}
	const index_supplier = ref(0)
	const changeSupplier = async (e, goods) => {
		const supplier_select = list_suppliers.value[e.detail.value]
		//应当重新绑定供应商了
		let supplierId_pre = goods.supplierId //预留之前的供应商id
		goods.supplierId = supplier_select.id

		//进行提交
		const url = 'xcx/info/supplier/bindSupplierGoods?mdId=' + userinfo.mdId + "&pre_supplierId=" + supplierId
			.value
		const { data } = await uni.$http.post(url, goods)
		if (data.code == 200) {
			goods.supplierName = supplier_select.supplierName
			uni.$showMsg("更新成功")
		} else {
			uni.$showMsg(data.msg)
			goods.supplierId = supplierId_pre
		}

	}
</script>

<style lang="scss">
	.container {
		font-size: 13px;

		.item {
			padding: 6px 2px;

			.btn {
				border: 1px lightgrey solid;
				font-size: 12px;
				background-color: #fbb957;
				padding: 2px 8px;
				border-radius: 4px;

				&:active {
					background-color: gainsboro;
				}
			}
		}
	}
</style>