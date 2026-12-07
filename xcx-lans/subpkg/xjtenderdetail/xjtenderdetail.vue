<template>
	<view class="container">
		<view class="header">
			<view class="money-item">
				<text>最低单价金额:&ensp;{{xyInfo.money_min_price}}</text>
				<text>最低订单金额:&ensp;{{xyInfo.money_min_order}}</text>
			</view>
			<view class="money-item">
				<text>最高单价金额:&ensp;{{xyInfo.money_max_price}}</text>
				<text>最高订单金额:&ensp;{{xyInfo.money_max_order}}</text>
			</view>
			<view class="money-item">
				<text>当前单价金额:&ensp;{{xyInfo.money_curr_price}}</text>
				<text>当前订单金额:&ensp;{{xyInfo.money_curr_order}}</text>
			</view>
		</view>
		<scroll-view scroll-y="true" :style="{height:scroll_height+'px'}">
			<view class="supplier-item" v-for="supplier in xyInfo.list_items" :key="supplier.id">
				<view class="title-supplier">
					<text class="supplierInfo">{{supplier.supplierName}}</text>
					<text class="supplierInfo">单价金额:&ensp;{{supplier.money_price}}</text>
					<text class="supplierInfo">订单金额:&ensp;{{supplier.money_order}}</text>
				</view>
				<view class="xyitem-detail" v-for="item in supplier.list_items" :key="item.id">
					<uni-row>
						<uni-col :span="10">
							<view>{{item.goodsName}}</view>
							<view style="font-size: 10px;">({{item.orderCount}} / {{item.goodsUnit}})</view>
						</uni-col>
						<uni-col :span="8">
							<view style="display: flex; align-items: center;">
								<text>{{item.goodsPrice?? '无'}}&ensp;</text>
								<text style="padding: 0px 4px;     color: #e85827;font-size: 10px;border: 1px solid #e85827; border-radius: 4px;"
									v-if="item.goodsPrice">第{{item.rank + 1}}名</text>
							</view>
						</uni-col>
						<uni-col :span="6" v-if="item.goodsPrice">
							<view style="text-align: right;">
								<text  :class="tab_index == 3 ? 'btn_no' : 'btn'" @click="openSuppliersDialog(item)" >选择供应商</text>
							</view>
						</uni-col>
					</uni-row>
				</view>
				<view class="other">
					<uni-collapse v-if="supplier.supplierId">
						<uni-collapse-item title="">
							<view class="other-content" v-for="(detail,index) in supplier.list_other_details" :key="index">
								<uni-row>
									<uni-col :span="10">
										<view>{{detail.goodsName}}</view>
										<view style="font-size: 10px;">({{detail.orderCount}} / {{detail.goodsUnit}})
										</view>
									</uni-col>
									<!-- <uni-col :span="8">{{detail.goodsPrice?? '无'}}</uni-col> -->
									<uni-col :span="8">
										<view style="display: flex; align-items: center;">
											<text>{{detail.goodsPrice?? '无'}}&ensp;</text>
											<text style="padding: 0px 4px;     color: #e85827;font-size: 10px;border: 1px solid #e85827; border-radius: 4px;"
												v-if="detail.goodsPrice">第{{detail.rank + 1}}名</text>
										</view>
									</uni-col>
									<uni-col :span="6" v-if="detail.goodsPrice">
										<view style="text-align: right;">
											<text class="btn">...</text>
										</view>
									</uni-col>
								</uni-row>
							</view>
						</uni-collapse-item>
					</uni-collapse>
				</view>
			</view>
			<!-- 没有入选的供应商 -->
			<view class="other-supplier">
				<view style="font-weight: bold;margin-bottom: 6px;">未入选供应商</view>
				<view class="supplier-item2" v-for="(supplier,index) in xyInfo.list_other_items" :key="index">
					<text>{{supplier.supplierName}}</text>
				</view>
			</view>
		</scroll-view>
		<!-- 其他供应商选择 -->
		<uni-popup ref="popup_suppliers" background-color="#fff" :is-mask-click="true">
			<view class="popup-content">
				<view class="header">
					<text>{{clickItem.goodsName}} / {{clickItem.orderCount}}{{clickItem.goodsUnit}}</text>
				</view>
				<radio-group @change="radioChange">
					<scroll-view scroll-y="true" style="height: 30vh;">
						<view class="item" v-for="detail in list_details" :key="detail.id">
							<label>
								<uni-row>
									<uni-col :span="12">{{detail.supplierName}}</uni-col>
									<uni-col :span="6">{{detail.goodsPrice}}</uni-col>
									<uni-col :span="6">
										<radio :value="detail.supplierId" style="transform: scale(0.6);"
											:checked="detail.supplierId == clickItem.supplierId" />
									</uni-col>
								</uni-row>
							</label>
						</view>
					</scroll-view>
				</radio-group>
				<view class="footer">
					<view class="sure" @click="selectSupplierSure">确定</view>
				</view>
			</view>

		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onLoad,
		onPullDownRefresh
	} from "@dcloudio/uni-app"
	import {
		ref
	} from "vue"
	var orderId = -1
	var cgId = -1
	var tab_index = -1
	const scroll_height = ref(300)
	const xyInfo = ref([])
	const popup_suppliers = ref()
	onLoad((options) => {
		orderId = options.orderId
		cgId = options.uid
		tab_index = options.tab_index
		scroll_height.value = uni.getSystemInfoSync().windowHeight - 80
		onSearch()
	})
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
	const onSearch = (cb) => {
		//获取详单
		uni.$http.get("xcx/xy/findById_detail_cg_sync", {
			orderId,
			cgId
		}).then(res => {
			if (res.data.code == 200) {
				xyInfo.value = res.data.data
			}
		}).finally(() => {
			cb && cb()
		});

	}

	const clickItem = ref({})
	const list_details = ref([])
	const openSuppliersDialog = (item) => {
		if(tab_index == 3){
			return
		}
		//去服务端--查找此item已经提供报价的供应商---
		uni.$http.get('xcx/xyItem/getDetailsByItemId', {
			itemId: item.id
		}).then(res => {
			if (res.data.code == 200) {
				list_details.value = res.data.data
				clickItem.value = item
				popup_suppliers.value.open("center")
			}
		})



	}
	var clickDetail = ref({})
	const radioChange = (evt) => {
		let curr_supplierId = evt.detail.value
		//找到对应的detail
		clickDetail.value = list_details.value.find(detail => detail.supplierId == curr_supplierId)
	}
	const selectSupplierSure = () => {
		//1.查看供应商是否有有改变
		if (clickDetail.value.supplierId) { //说明点击了radio了
			if (clickDetail.value.itemId == clickItem.value.id) { //说明是同一个item
				if (clickDetail.value.supplierId != clickItem.value.supplierId) { //说明改变了 
					//1.提交--重新绑定
					uni.$http.post("xcx/xyItem/bindSupplier", clickDetail.value).then(res => {
						if (res.data.code == 200) {
							//重新分配
							onSearch()
						}
					})
				} else {
					console.log('没有改变')
				}

			} else {

			}
		} else {

		}





		popup_suppliers.value.close()

	}
</script>

<style lang="scss">
	.container {
		padding: 4px 8px;
		font-size: 13px;

		.header {
			padding: 4px 0px;
			margin-bottom: 4px;
			background-color: white;

			.money-item {
				display: flex;
				justify-content: space-between;
				align-items: center;

			}
		}

		.supplier-item {
			margin-bottom: 12px;
			background-color: white;
			padding: 4px 8px;

			.title-supplier {
				display: flex;
				justify-content: space-between;
				align-items: center;
				margin-bottom: 6px;

				.supplierInfo {
					font-weight: bold;
				}
			}

			.xyitem-detail {
				padding: 4px 0px;

				.btn {
					background-color: aquamarine;
					padding: 2px 10px;
					border-radius: 4px;
					font-size: 12px;

					&:active {
						background-color: #1a81ff;
					}
				}
				.btn_no{
					background-color: lightgray;
					padding: 2px 10px;
					border-radius: 4px;
					font-size: 12px;
				}
			}

			.other {
				.other-content {}

				:deep(.uni-collapse-item__title-text) {
					text-align: center;
					color: red;
				}
			}
		}


		.other-supplier {
			background-color: white;
			padding: 4px 8px;

			.supplier-item2 {
				padding: 2px 0px;
			}
		}

		.popup-content {
			width: 80vw;
			height: 40vh;
			padding: 8px 10px;

			.header {
				text-align: center;
				border-bottom: 1px solid lightgray;
			}

			.item {}

			.footer {
				height: 6vh;
				display: flex;
				align-items: center;

				.sure {
					width: 100%;
					text-align: center;
					padding: 6px 0px;
					color: white;
					background-color: #10c8ff;

					&:active {
						background-color: #1a81ff;
					}
				}
			}
		}
	}
</style>