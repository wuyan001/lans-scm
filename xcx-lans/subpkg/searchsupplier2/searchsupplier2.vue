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
						<text class="xiugai" v-if="pojo.supplier?.type == SupplierType.NORMAL"
							@click.prevent.stop="changePrice(pojo)">修改单价</text>
					</view>
					<view class="item_1">
						<text>服务门店：{{pojo.supplier.relaShopCount}}家</text>
					</view>
					<view class="item_1">
						<text>联系人：{{pojo.supplier.linkman}}</text>
					</view>
					<view class="item_2">
						<text>联系电话：{{pojo.supplier.mobile}}</text>
					</view>

				</view>


			</view>
		</view>


		<!-- 价格输入对话框 -->
		<uni-popup ref="priceDialog" type="dialog">
			<uni-popup-dialog ref="inputClose" mode="input" :title="orderItem?.goodsName"
				:value="clickSupplier?.goodsPrice || ''" placeholder="请输入价格"
				@confirm="priceConfirmDialog"></uni-popup-dialog>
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
	import { SupplierType } from '@/utils/commonutils'
	const goodsId = ref()
	const list_supplier = ref([])
	var timer = null
	const userinfo = useUserStore().userinfo
	onLoad((options) => {
		goodsId.value = options.goodsId
		const goodsName = options.goodsName
		const goodsUnit = options.goodsUnit
		uni.setNavigationBarTitle({
			title: goodsName + '/' + goodsUnit
		})
		searchSuppliersByGoodsId()
	})
	const searchSuppliersByGoodsId = async () => {
		const {
			data
		} = await uni.$http.get('xcx/match/listSupplierByGoodsId', {
			goodsId: goodsId.value,
			uid: userinfo.uid
		})
		list_supplier.value = data.data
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
				goodsId: goodsId.value,
				uid: userinfo.uid
			})
			list_supplier.value = data.data
		}


	}
	const clickSupplier = ref()
	const priceDialog = ref()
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
		const uid = userinfo.uid
		const {
			data
		} = await uni.$http.get('xcx/match/changeSupplierByGoods?uid=' + uid + "&goodsId=" + goodsId.value +
			"&supplierId=" + pojo.supplierid + "&goodsPrice=" + (pojo.goodsPrice || '0'))
		if (data.code == 200) {
			// 通知上个页面更新对应商品的供应商信息
			uni.$emit('updateGoodsSupplier', {
				goodsId: goodsId.value,
				supplierId: pojo.supplierid,
				supplierName: pojo.supplier?.supplierName,
				goodsPrice: pojo.goodsPrice
			})
			uni.navigateBack()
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