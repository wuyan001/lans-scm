<template>
	<view class="container">
		<view class="search-box">
			<uni-search-bar @input="input" placeholder="请输入货品名称" :focus="true" :radius="100"
				cancelButton="none"></uni-search-bar>
		</view>
		<view class="content">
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
						<picker @change="e => changeSupplier(e,goods)" :value="index_supplier"
							:range="list_suppliers_strs">
							<text class="btn">更换</text>
						</picker>
					</uni-col>
				</uni-row>
				<view style="color: red;font-size: 10px;">
					({{goods.supplierName || "无供应商"}})
				</view>

			</view>

		</view>
	</view>
</template>

<script setup>
	import { onMounted, ref } from "vue"
	import { useUserStore } from "@/stores/user";
	const userinfo = useUserStore().userinfo
	let timer = null
	const list_goods = ref([])
	const list_suppliers = ref([])
	const list_suppliers_strs = ref([])
	const index_supplier = ref(0)
	const input = (val) => {
		clearTimeout(timer)
		timer = setTimeout(() => {
			searchGoods(val)
		}, 500)
	}
	onMounted(() => {
		listMdSuppliers()
	})
	const listMdSuppliers = async () => {
		const { data } = await uni.$http.get("xcx/info/supplier/listMdSuppliers", { mdId: userinfo.mdId })
		if (data.code == 200) {
			list_suppliers.value = data.data
			list_suppliers_strs.value = data.data.map(item => item.supplierName)
		}
	}
	const changeSupplier = async (e, goods) => {

		const supplier_select = list_suppliers.value[e.detail.value]
		//应当重新绑定供应商了
		let supplierId_pre = goods.supplierId //预留之前的供应商id
		goods.supplierId = supplier_select.id

		//进行提交
		const url = 'xcx/info/supplier/bindSupplierGoods?mdId=' + userinfo.mdId + "&pre_supplierId=" +
			supplierId_pre
		const { data } = await uni.$http.post(url, goods)
		if (data.code == 200) {
			goods.supplierName = supplier_select.supplierName
			uni.$showMsg("更新成功")
		} else {
			goods.supplierId = supplierId_pre
			uni.$showMsg(data.msg)
		}

	}
	const searchGoods = async (goodsName) => {
		if (!goodsName) {
			list_goods.value = []
			return
		}
		const { data } = await uni.$http.get('xcx/info/supplier/searchGoodsDim?goodsName=' + goodsName + "&mdId=" +
			userinfo.mdId + "&enterpriseId=" + userinfo.enterpriseId)
		list_goods.value = data.data
	}
</script>

<style lang="scss">
	.container {
		font-size: 13px;

		.search-box {
			position: sticky;
			top: 0;
			z-index: 999;
		}

		.content {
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
	}
</style>