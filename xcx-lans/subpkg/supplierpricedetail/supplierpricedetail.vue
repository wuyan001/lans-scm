<template>
	<view class="container">
		<view class="header">
			<view>询价期间:&ensp;{{order.quoteStartTime}} 至 {{order.quoteEndTime}}</view>
			<view>报价失效:&ensp;{{order.loseTime}}</view>
		
			<view>报价属性:&ensp;{{order.allQuote ? '全部报价' : '部分报价'}}</view>
			<view style="display: flex;justify-content: space-between;align-items: center;">
				<text>数&ensp;&ensp;&ensp;&ensp;量:&ensp;{{order.count}}</text>
				<text class="btn_select_suppliers" @click="submit">提交</text>
			</view>
		</view>
		<scroll-view class="table" :style="{height:scroll_height+'px'}" scroll-y="true">
			<view class="table-header">
				<uni-row>
					<uni-col :span="10">商品名称</uni-col>
					<uni-col :span="6">规格</uni-col>
					<uni-col :span="4">单位</uni-col>
					<uni-col :span="4">订单量</uni-col>
				</uni-row>
			</view>

			<view v-for="item in order.list_items" :key="item.id" class="table-item" @click="clickRow(item)">
				<uni-row>
					<uni-col :span="10">{{item.goodsName}}</uni-col>
					<uni-col :span="6">
						<view style="height: 30px;">{{item.goodsSpec}}</view>
					</uni-col>
					<uni-col :span="4">{{item.goodsUnit}}</uni-col>
					<uni-col :span="4">{{item.orderCount}}</uni-col>
				</uni-row>
				<uni-row>
					<uni-col :span="24">
						<text @click.prevent="resetGoodsPrice(item)">价格:&ensp;{{item.tempSupplierGoodsPrice}}</text>
					</uni-col>
				</uni-row>
			</view>

		</scroll-view>
		<!-- 价格输入对话框 -->
		<uni-popup ref="priceDialog" type="dialog">
			<uni-popup-dialog ref="inputClose" mode="input" :title="clickItem.goodsName" :value="clickItem.tempSupplierGoodsPrice"
				placeholder="请输入价格" @confirm="priceConfirmDialog"></uni-popup-dialog>
		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onLoad
	} from "@dcloudio/uni-app"
	import {
		ref
	} from "vue";
	const order = ref({})
	const priceDialog = ref()
	const scroll_height = ref(300)
	var supplierId = -1

	onLoad((options) => {
		let orderId = options.orderId
		 supplierId = options.supplierId
		scroll_height.value = uni.getSystemInfoSync().windowHeight - 110
		onSearch(orderId, supplierId)
	})
	const onSearch = (orderId, supplierId) => {
		//获取详单
		uni.$http.get("xcx/xy/findById_supplier", {
			orderId,
			supplierId
		}).then(res => {
			if (res.data.code == 200) {
				order.value = res.data.data
				uni.setNavigationBarTitle({
					title: order.value.title
				})
			}
		});
	}
	const clickItem = ref({
		goodsName: '',
		tempSupplierGoodsPrice: ''
	})
	const clickRow = (item) => {
		clickItem.value = item
		priceDialog.value.open()
	}
	const priceConfirmDialog = (val) => {
		if (isNaN(parseFloat(val))) {
			uni.$showMsg('请重新输入')
		} else {
			clickItem.value.tempSupplierGoodsPrice = val
		}
	}
	const resetGoodsPrice = (item) => {
		uni.showModal({
			content: "确定重置此价格吗",
			success: (res) => {
				if (res.confirm) {
					item.tempSupplierGoodsPrice = null
				}
			}
		})
	}
	const submit = () => {
		if (order.value.allQuote) { //全部报价---必须都有价格
			let item_goods = order.value.list_items.find(item => item.tempSupplierGoodsPrice == null || item.tempSupplierGoodsPrice.length == 0 )
			if (item_goods) return uni.$showMsg(item_goods.goodsName + "未设置价格")
		} else { //部分报价--有一个选了供应商就可以了
			let item_goods = order.value.list_items.find(item => item.tempSupplierGoodsPrice)
			if (item_goods == null) return uni.$showMsg("请给商品设置价格")
		}
		uni.showModal({
			content: "确认提交吗",
			success: (res) => {
				if (res.confirm) {
					uni.$http.post("xcx/xyItem/setGoodsPrice?supplierId="+supplierId, order.value).then(res => {
						if(res.data.code == 200){
							uni.$showMsg("已提交")
							//返回到上一页
							uni.navigateBack()
						}
					})
				}
			}
		})
	}
	
</script>

<style lang="scss">
	.container {
		font-size: 13px;

		.header {
			padding: 10px;
			background-color: white;
			margin: 4px 8px;
			border-radius: 8px;

			.btn_select_suppliers {
				padding: 4px 10px;
				background-color: aquamarine;
				border-radius: 4px;
				font-size: 12px;

				&:active {
					background-color: aqua;
				}
			}
		}

		.table {
			background-color: white;
			padding-left: 8px;

			.table-header {
				border-bottom: 1px lightgray solid;
				font-size: 15px;
				color: black;
				font-weight: bold;
			}

			.table-item {
				border-bottom: 1px lightgray solid;
				padding: 2px 0px 8px;
			}
		}



	}
</style>