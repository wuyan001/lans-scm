<template>
	<view class="container">
		<view class="content">
			<uni-collapse>
				<view class="item" v-for="(pojo,index) in list_data" :key="index">
					<uni-collapse-item :open="true">
						<template v-slot:title>
							<view class="title-container">
								<div class="title">
									<uni-row>
										<uni-col :span="16">
											<view style="font-size: 16px;color: black;">{{pojo.goodsTypeName}}</view>
										</uni-col>
										<uni-col :span="8">
											<view class="subtitle">金额：{{pojo.sum}}</view>
										</uni-col>
									</uni-row>
									<!-- 	<view class="subtitle">

									</view> -->
								</div>
								<view
									style="padding-left: 6px; padding-bottom: 8px; font-size: 10px; border-bottom: 0.1px lightgray solid;">
									品种数量：{{pojo.count_orderitem}}</view>
							</view>
						</template>
						<view class="content-title">
							<uni-row>
								<uni-col :span="6">食材名称</uni-col>
								<uni-col :span="2">单位</uni-col>
								<uni-col :span="3">单价</uni-col>
								<uni-col :span="2" :offset="1">数量</uni-col>
								<uni-col :span="8" :offset="1">供应商</uni-col>
							</uni-row>
						</view>


						<view class="itemdetail" v-for="item in pojo.list_orderitems" :key="item.id">
							<uni-row>
								<uni-col :span="6">{{item.goodsName}}</uni-col>
								<uni-col :span="2">{{item.unit}}</uni-col>
								<uni-col :span="3">¥{{item.goodsPrice}}</uni-col>
								<uni-col :span="2" :offset="1">{{item.orderCount}}</uni-col>
								<uni-col :span="8" :offset="1">
									<view
										:class="{disabled:item.state == OrderItemState.WEIGHTDJ || item.state == OrderItemState.WEIGHTBACKDJ}"
										class="supplier" @click="chagneSupplierDialog(index,item)">
										{{item.temp_supplierName}}
									</view>
								</uni-col>
							</uni-row>
						</view>
					</uni-collapse-item>
				</view>
			</uni-collapse>
		</view>
		<view class="bottom">
			<button type="primary" style=" background-color:#4f6c7a;  margin-left: 12px; margin-right: 12px;"
				@click="cigoupreview">返回列表</button>
		</view>
	</view>
</template>

<script setup>
	import {
		ref,
		onMounted
	} from 'vue';
	import {
		timeformate_ymd_tomorrow
	} from '@/utils/commonutils.js'
	import { onShow, onUnload, onLoad } from '@dcloudio/uni-app'
	// import { timeformate } from '@/utils/commonutils.js';
	import {
		useUserStore
	} from '@/stores/user.js'
	import {
		OrderItemState
	} from '@/utils/commonutils.js';
	const userinfo = useUserStore().userinfo
	const plainTime = ref(timeformate_ymd_tomorrow())
	const list_data = ref([])
	const supplierId = ref()
	// const exterpurchase = ref(false)
	onLoad((options) => {
		plainTime.value = options.plainTime
		supplierId.value = options.supplierId
		// exterpurchase.value = options.exterpurchase
		uni.setNavigationBarTitle({
			title: options.plainTime
		})
		onSearch()
	})

	onShow(() => {
		uni.$once('changesupplier', (orderItem) => {
			select_orderitem.value.supplierId = orderItem.supplierid
			select_orderitem.value.goodsPrice = orderItem.goodsPrice
			select_orderitem.value.temp_supplierName = orderItem.temp_supplierName

			//计算金额
			const select_pojo = list_data.value[select_pojo_index.value]
			let sum_money = 0
			select_pojo.list_orderitems.forEach(item => {
				const sum_item = item.goodsPrice * item.orderCount
				sum_money += sum_item
			})
			select_pojo.sum = sum_money

		})
	})
	onUnload(() => {
		uni.$off()
	})




	// const pop_supplier = ref()
	const select_orderitem = ref()
	const select_pojo_index = ref() //用来计算金额的
	const list_supplier = ref([])
	const chagneSupplierDialog = async (index, item) => {
		if (!item.replaceSupplier) return uni.$showMsg("此供应商不可替换")
		if (item.state == OrderItemState.WEIGHTDJ || item.state == OrderItemState.WEIGHTBACKDJ) return uni
			.$showMsg("此详单已完成,不可修改")
		select_orderitem.value = item
		select_pojo_index.value = index
		uni.navigateTo({
			//传递对象---使用json即可
			url: '/subpkg/searchsupplier/searchsupplier?orderItem=' + JSON.stringify(item)
		})
	}

	const onSearch = async () => {
		const {
			data
		} = await uni.$http.get('xcx/match/listOrderItemsByPlainTime', {
			uid: userinfo.uid,
			plainTime: plainTime.value,
			supplierId: supplierId.value,
			// exterpurchase:exterpurchase.value
		})
		if (data.code == 200) {
			list_data.value = data.data
		} else {
			uni.$showMsg(data.msg)
		}

	}



	const cigoupreview = () => {
		//1.有供应商未匹配

		//2.页面跳转
		uni.navigateTo({
			url: '/subpkg/cgsupplierlist/cgsupplierlist?&plainTime=' + plainTime.value
		})
	}
</script>

<style lang="scss">
	.container {
		display: flex;
		height: 100vh;
		box-sizing: border-box;
		overflow: hidden;
		flex-direction: column;
		position: relative;

		.content {
			flex: 1;
			margin-top: 8px;
			overflow-y: auto;
			margin-bottom: 50px;

			.uni-collapse {
				background-color: #eff0f1;

				.item {
					width: 96%;
					box-sizing: border-box;
					border-radius: 6px;
					margin: 10px auto;
					background-color: white;

					.title-container {

						// height: 30px;
						.title {
							// display: flex;
							padding: 4px 6px 0px;
							// align-items: center;
							// justify-content: space-between;
							// border-bottom: 0.1px lightgray solid;

							.subtitle {
								font-size: 13px;

							}
						}
					}


					.content-title {
						color: lightgray;
						margin-bottom: 15px;

						.uni-row {
							.uni-col {
								&:nth-child(1) {
									padding-left: 4px !important;
								}

								&:nth-child(3) {
									text-align: center;
								}


							}
						}

					}

					.itemdetail {
						.uni-row {
							padding: 4px 6px;

							.uni-col {
								line-height: 14px;

								.supplier {
									color: #fbb957;
									// text-align: center;
									white-space: nowrap;

									// border-bottom: 1px blue solid;

									&:active {
										color: lightgray;
										// border-bottom: 1px darkblue solid;
									}

									&.disabled {
										color: darkgray;
										// border-bottom: 1px darkgray solid;
									}
								}
							}
						}



						&:nth-last-child(1) {
							padding-bottom: 12px;
						}
					}
				}
			}



		}

		.bottom {
			position: absolute;
			height: 50px;
			width: 100%;
			bottom: 0;
			left: 0;
		}

		.suppliercontent {
			width: 700rpx;
			height: 70vh;
			overflow: auto;
			border-radius: 8px;
			background-color: white;
			padding: 4px 8px;

			.title {
				text-align: center;
				border-bottom: 1px lightgray solid;
				margin-bottom: 2px;

			}

			.list {
				.item {
					font-size: 13px;
					padding: 4px 8px;

					&:active {
						background-color: darkgray;
					}

				}
			}
		}
	}
</style>