<template>
	<view class="container">
		<uni-search-bar @input="input" :radius="100" placeholder="请输入供应商名称" cancelButton="none"></uni-search-bar>
		<view class="suppliercontent">
			<view class="list">
				<view class="item" v-for="(pojo,i) in list_supplier" :key="pojo.supplierid"
					@click="changeSupplier(pojo)">

					<view class="item_1">
						<view class="suppliername">供应商名称：{{pojo.supplier?.supplierName}}</view>
					</view>
					<view class="item_2">
						<text>商品单价：{{pojo.goodsPrice}}</text>
						<text class="xiugai" @click.prevent.stop="changePrice(pojo)">修改单价</text>
					</view>
					<view class="item_1">
						<text>服务门店：{{pojo.supplier.relaShopCount}}家</text>
					</view>
					<view class="item_1">
						<text>联系人：{{pojo.supplier.linkman}}</text>
					</view>
					<view class="item_2">
						<text>联系电话：{{pojo.supplier.mobile}}</text>
						<text v-if="pojo.supplier.type == SupplierType.TEMP" class="xiugai"
							@click.prevent.stop="unbind(pojo)">解&emsp;&emsp;绑 </text>
					</view>

				</view>


			</view>
		</view>

		<view class="bottom">
			<button type="primary" style=" background-color:#4f6c7a;  margin-left: 12px; margin-right: 12px;"
				@click="useTempSupplier">创建临时供应商</button>
		</view>
		<!-- 价格输入对话框 -->
		<uni-popup ref="priceDialog" type="dialog">
			<uni-popup-dialog ref="inputClose" mode="input" :title="orderItem?.goodsName"
				:value="clickSupplier?.goodsPrice || ''" placeholder="请输入价格"
				@confirm="priceConfirmDialog"></uni-popup-dialog>
		</uni-popup>
		<!-- 临时供应商对话框-->
		<uni-popup ref="supplierDialog" type="dialog">
			<uni-popup-dialog mode="input" title="供应商名称" value="" placeholder="请输入供应商"
				@confirm="supplierConfirmDialog"></uni-popup-dialog>
		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onLoad
	} from '@dcloudio/uni-app'
	import {
		useUserStore
	} from '@/stores/user'
	import {
		ref
	} from 'vue'
	import {
		SupplierType
	} from '../../utils/commonutils';
	const userinfo = useUserStore().userinfo
	//上一页面传递的是合并后的orderitem，所以此处使用goodsId
	// const suboids = ref()
	// const goodsId = ref()
	// const goodsName = ref()
	// const unit = ref()
	const orderItem = ref()
	const list_supplier = ref([])
	const list_supplier_default = ref([])
	const priceDialog = ref()
	const supplierDialog = ref()
	var timer = null

	onLoad((options) => {
		orderItem.value = JSON.parse(options.orderItem)
		// suboids.value = options.suboids
		// goodsName.value = options.goodsName
		// unit.value = options.unit
		// goodsId.value = options.goodsId
		uni.setNavigationBarTitle({
			title: orderItem.value.goodsName + '/' + orderItem.value.unit
		})
		searchSuppliersByGoodsId()
	})
	const searchSuppliersByGoodsId = async () => {
		if (list_supplier_default.value.length == 0) {
			const {
				data
			} = await uni.$http.get('xcx/match/listSupplierByGoodsId', {
				goodsId: orderItem.value.goodsId,
				uid: userinfo.uid
			})
			//设置能否解绑
			// data.data.forEach(item => item.relativeshop = item.supplier.list_mdIds.includes(userinfo.mdId))
			list_supplier.value = data.data
			list_supplier_default.value = data.data
		} else {
			list_supplier.value = list_supplier_default.value
		}

	}

	const input = (e) => {
		clearTimeout(timer)
		timer = setTimeout(() => {
			searchSuppliers(e.trim())
		}, 500)
	}
	//模糊查询供应商
	const searchSuppliers = async (suppliername_dim) => {
		if (suppliername_dim == '') {
			searchSuppliersByGoodsId()
		} else {
			const {
				data
			} = await uni.$http.get('xcx/match/listBySupplierNameDim', {
				suppliername_dim: suppliername_dim,
				goodsId: orderItem.value.goodsId,
				uid: userinfo.uid
			})
			//设置能否解绑
			// data.data.forEach(item => item.relativeshop = item.supplier.list_mdIds.includes(userinfo.mdId))
			list_supplier.value = data.data
		}


	}
	// const clear = ()=>{
	// 	searchSuppliersByGoodsId()
	// }

	const clickSupplier = ref()
	const changePrice = (supplier) => {
		clickSupplier.value = supplier
		priceDialog.value.open()
	}
	const priceConfirmDialog = (val) => {
		if (isNaN(parseFloat(val))) {
			uni.$showMsg('请重新输入')
		} else {
			clickSupplier.value.goodsPrice = val
		}
	}
	const changeSupplier = async (pojo) => {
		//确定使用这个了--应当提交了
		//确定单价与供应商id即可
		orderItem.value.supplierId = pojo.supplierid
		// orderItem.value.supplierId2 = pojo.supplierid  //两者id都设置为一样的
		orderItem.value.goodsPrice = pojo.goodsPrice
		orderItem.value.temp_supplierName = pojo.supplier.supplierName

		const uid = userinfo.uid
		const {
			data
		} = await uni.$http.post('xcx/match/changeSupplier?uid=' + uid, orderItem.value)
		if (data.code == 200) {
			uni.$emit('changesupplier', orderItem.value)
			uni.navigateBack()
		} else {
			uni.$showMsg(data.msg)
		}
	}
	const unbind = async (pojo) => {
		const {
			data
		} = await uni.$http.get('xcx/suppliergoods/unBindGoods', {
			goodsId: pojo.goodsid,
			supplierId: pojo.supplierid,
			mdId: userinfo.mdId
		})
		if (data.code == 200) {
			const index = list_supplier_default.value.findIndex(item => item.supplierid == pojo.supplierid)
			list_supplier.value.splice(index, 1)
		}

	}
	const useTempSupplier = () => {
		supplierDialog.value.open()
	}
	const supplierConfirmDialog = async (val) => {

		let supplierName = val.trim()
		if (!supplierName || supplierName.length == 0) {
			uni.$showMsg('供应商名称不能为空')
			return
		}
		//创建一个供应商---临时的
		const supplier_temp = {
			supplierName: supplierName,
			type: SupplierType.TEMP,
			enterpriseId: userinfo.enterpriseId,
			createBy: userinfo.nickname
		}
		const {
			data
		} = await uni.$http.post('xcx/supplier/createTempSupplier?mdId=' + userinfo.mdId, supplier_temp)
		if (data.code == 200) {
			//构建pojo
			const pojo = {
				goodsPrice: '0',
				relaShopCount: 0,
				// list_mdIds: [],
				supplierid: data.data.id,
				supplier: data.data,
				enterpriseId: userinfo.enterpriseId
			}
			list_supplier.value.unshift(pojo)
		} else {
			uni.$showMsg(data.msg)
		}


	}
</script>

<style lang="scss">
	.container {
		position: relative;
		height: 100vh;
		display: flex;
		flex-direction: column;

		.suppliercontent {
			flex: 1;
			overflow-y: auto;
			border-radius: 8px;
			width: 92%;
			margin: 0px auto;
			margin-bottom: 56px;
			background-color: white;
			padding: 4px 8px;

			.list {
				.item {
					font-size: 13px;
					padding: 4px 8px;
					border-bottom: 1px lightgray solid;
					// &:not(:last-child){
					// 	border-bottom: 1px lightgray solid;
					// }



					&:active {
						background-color: darkgray;
					}

					.item_1 {
						.suppliername {}
					}

					.item_2 {
						display: flex;
						justify-content: space-between;
						align-items: center;
					}



					.xiugai {
						border: 1px #e85827 solid;
						padding: 0px 8px;
						color: #e85827;
						border-radius: 4px;
					}
				}
			}
		}

		.bottom {
			width: 100%;
			position: absolute;
			bottom: 4px;
			left: 0;
		}
	}
</style>