<template>
	<view class="container">
		<view class="header">
			<view>询价期间:&ensp;{{order.quoteStartTime}} 至 {{order.quoteEndTime}}</view>
			<view>报价失效:&ensp;{{order.loseTime}}</view>
			<view>报价属性:&ensp;{{order.allQuote ? '全部报价' : '部分报价'}}</view>
			<view style="display: flex;justify-content: space-between;align-items: center;">
				<text>数&ensp;&ensp;&ensp;&ensp;量:&ensp;{{order.count}}</text>
				<text class="btn_select_suppliers" @click="gotPage">策略评估</text>
				<text class="btn_select_suppliers" v-if="tab_index == 1 || tab_index == 2" @click="publishOrder">发布</text>
			</view>
		</view>
		<scroll-view class="table" :style="{height:scroll_height+'px'}" scroll-y="true">

			<view v-for="item in order.list_items" :key="item.id" class="table-item">
				<view class="table-header">
					<uni-row>
						<uni-col :span="10">商品名称</uni-col>
						<uni-col :span="6">规格</uni-col>
						<uni-col :span="4">单位</uni-col>
						<uni-col :span="4">订单量</uni-col>
					</uni-row>
				</view>
				<uni-row>
					<uni-col :span="10">
						<text style="color: chocolate; font-weight: bold;">{{item.goodsName}}</text>
					</uni-col>
					<uni-col :span="6">
						<view style="height: 24px;">{{item.goodsSpec}}</view>
					</uni-col>
					<uni-col :span="4">{{item.goodsUnit}}</uni-col>
					<uni-col :span="4" v-if="item.orderCount != '0'">{{item.orderCount}}</uni-col>
				</uni-row>
				<view class="table-quote">
					<view class="table-quote-header">
						<uni-row>
							<uni-col :span="10">供应商名称</uni-col>
							<uni-col :span="6">报价</uni-col>
						</uni-row>
					</view>
					<radio-group @change="evt => changeSupplier(evt,item)" >

						<label class="table-quote-item" v-for="(detail,index) in item.list_items" :key="detail.id">
							<uni-row>
								<uni-col :span="10">{{detail.supplierName}}</uni-col>

								<uni-col :span="6" v-if="detail.goodsPrice != '99999'">{{detail.goodsPrice}}</uni-col>
								<uni-col :span="6" v-else>&ensp;</uni-col>



								<uni-col :span="4">&ensp;</uni-col>
								<uni-col :span="4" v-if="detail.goodsPrice != '99999'">
									<radio :value="detail.supplierId" :checked="item.supplierId == detail.supplierId"
										style="transform: scale(0.6);" :disabled="tab_index == 3"/>
								</uni-col>
							</uni-row>
						</label>
					</radio-group>
					<!-- <view class="table-quote-item" v-for="(detail,index) in item.list_items" :key="detail.id">
						<uni-row>
							<uni-col :span="10">{{detail.supplierName}}</uni-col>
							<uni-col :span="6" v-if="detail.goodsPrice != '99999'">{{detail.goodsPrice}}</uni-col>
						</uni-row>
					</view> -->
				</view>
			</view>


		</scroll-view>





	</view>
</template>

<script setup>
	import {
		onLoad,
		onShow,
		onPullDownRefresh
	} from "@dcloudio/uni-app"
	import {
		ref
	} from "vue"
	const scroll_height = ref(300)
	var orderId = -1
	var cgId = -1
	var tab_index = -1
	onLoad((options) => {
		orderId = options.orderId
		cgId = options.uid
		tab_index = options.tab_index
		scroll_height.value = uni.getSystemInfoSync().windowHeight - 110
	})
	onShow(() => {
		onSearch()
	})
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
	const order = ref({})
	const onSearch = (cb) => {
		//获取详单
		uni.$http.get("xcx/xy/findById_detail_cg", {
			orderId,
			cgId
		}).then(res => {
			if (res.data.code == 200) {
				order.value = res.data.data
				uni.setNavigationBarTitle({
					title: order.value.title
				})
			}
		}).finally(() => {
			cb && cb()
		});

	}
	const gotPage = () => {
		uni.navigateTo({
			url: "/subpkg/xjtenderdetail/xjtenderdetail?orderId=" + orderId + "&uid=" + cgId+"&tab_index="+tab_index
		})
	}
	const changeSupplier = (evt, item) => {
		let supplierId = evt.detail.value
		let detail = item.list_items.find(item => item.supplierId == supplierId)

		//进行绑定
		uni.$http.post("xcx/xyItem/bindSupplier", detail).then(res => {
			if (res.data.code == 200) {
				// onSearch()
				uni.$showMsg("绑定成功")
			}
		})
	}
	
	const publishOrder = ()=>{
		//1.校验数据是否满足发布的条件
      let list_no_quotes =  order.value.list_items.filter(item => item.supplierId == null)
	  let content = "确认发布吗"
	  if(list_no_quotes.length > 0 ){
		  content="有"+list_no_quotes.length+"个货品未报价，确认发布吗"
	  }
		uni.showModal({
			content:content,
			success:function(res){
				if(res.confirm){
					uni.$http.get("xcx/xy/publishOrder_cg_pszx",{orderId,cgId}).then(res =>{
						if(res.data.code == 200){
							//返回上一个界面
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
			width: 96%;
			margin: 0 auto;

			.table-header {
				// border-bottom: 1px lightgray solid;
				// font-size: 15px;
				color: black;
				font-weight: bold;
			}

			.table-item {
				background-color: white;
				padding: 4px 8px;
				margin-bottom: 8px;
				border-radius: 12px;

				.table-quote {
					background-color: white;

					.table-quote-header {
						// border-bottom: 1px lightgray solid;
						// font-size: 15px;
						color: black;
						font-weight: bold;
					}

					.table-quote-item {
						// border-bottom: 1px lightgray solid;
						padding: 2px 0px 8px;
					}
				}
			}
		}
	}
</style>