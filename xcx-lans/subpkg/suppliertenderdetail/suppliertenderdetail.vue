<template>
	<view class="container">
		<view class="header">
			<view>询价期间:&ensp;{{order.quoteStartTime}} 至 {{order.quoteEndTime}}</view>
			<view>报价失效:&ensp;{{order.loseTime}}</view>

			<view>报价属性:&ensp;{{order.allQuote ? '全部报价' : '部分报价'}}</view>
			<view style="display: flex;justify-content: space-between;align-items: center;">
				<text>数&ensp;&ensp;&ensp;&ensp;量:&ensp;{{order.count}}</text>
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
			<view v-for="item in list_data" :key="item.id" class="table-item" @click="clickRow(item)">
				<uni-row>
					<uni-col :span="10">
						<text>{{item.goodsName}}&ensp;</text>
						<text class="bid" v-if="item.supplierId == supplierId">中标</text>
					</uni-col>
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


	const scroll_height = ref(300)
	var supplierId = -1

	const list_data = ref([])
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
				let list_bid = order.value.list_items.filter(item => item.supplierId == supplierId)
				let list_no_bid = order.value.list_items.filter(item => item.supplierId != supplierId)
				list_data.value = list_bid.concat(list_no_bid)
				uni.setNavigationBarTitle({
					title: order.value.title
				})
			}
		});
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

				.bid {
					font-size: 10px;
					border-radius: 4px;
					color: #ff710d;
					border: 1px solid #ff710d;
					padding: 0px 2px;
				}
			}
		}



	}
</style>