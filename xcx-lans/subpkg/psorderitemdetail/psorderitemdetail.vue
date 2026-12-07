<template>
	<view class="container">
		<view class="header">
			<view>货品名称：{{orderItem.goodsName}}</view>
			<view>货品单位：{{orderItem.unit}}</view>
			<view>订货总量：{{orderItem.orderCount}}</view>
			</view>
		<view class="content">
			<view class="order" v-for="(order) in list_data " :key="order.mdId">
			    <view class="order-header">
					<text>下单门店：{{order.mdName}}</text>
					<text>下单数量：{{order.count_goods_total}}</text>
								
				</view>
				 <view class="item" v-for="item in order.list_items" :key="item.id" @click="changeCount(order,item)">
					 <text>{{item.dept_name}}</text>
					 <text>{{item.orderCount}}</text>
				 </view>
				 
			</view>
		</view>
		<!-- 价格输入对话框 -->
		<uni-popup ref="refCountDialog" type="dialog">
			<uni-popup-dialog  mode="input" :title="clickItem?.dept_name" placeholder="请输入数量"
				@confirm="orderCountConfirmDialog"></uni-popup-dialog>
		</uni-popup>
	</view>
</template>

<script setup>
 import {onLoad} from "@dcloudio/uni-app"
 import {ref} from "vue"
 const orderItem = ref({})
 const list_data = ref([])
 const refCountDialog = ref()
 const clickItem = ref()
 const clickOrder = ref()
 onLoad((options)=>{
	 orderItem.value = JSON.parse(options.orderItem)
	 uni.setNavigationBarTitle({
	 	title:orderItem.value.goodsName
	 })
	

	 
	  onSearch()
 })
 const onSearch =async  ()=>{
	const {data}  = await  uni.$http.get('xcx/match/listOrderItemDetails',{subids:orderItem.value.subids})
	list_data.value = data.data
 }
 const changeCount = (order,item)=>{
	 clickOrder.value = order
	 clickItem.value  = item
	 refCountDialog.value.open()
 }
 
 const orderCountConfirmDialog =async  (val) => {
 	if(isNaN(parseFloat(val))){
 		uni.$showMsg('请重新输入')
 	}else{
 	const orderCount_pre = clickItem.value.orderCount
 	clickItem.value.orderCount = val
 	//判断是否是零
 	 const { data} = await uni.$http.post('xcx/orderitem/updateOrderItem',clickItem.value)
 		if(data.code == 200){
			uni.$showMsg("更新成功")
			//计算当前订单的数量
			var total_count = 0
			clickOrder.value.list_items.forEach(item =>{
				total_count += parseFloat(item.orderCount)
			})
			clickOrder.value.count_goods_total = total_count.toFixed(1)
			//计算所有订单的数量
			var total_count_order = 0
			list_data.value.forEach(order =>{
				total_count_order += parseFloat(order.count_goods_total)
			})
		  orderItem.value.orderCount = total_count_order.toFixed(1)
		  refCountDialog.value.close()
		  uni.$emit('changeOrderCount', orderItem.value.orderCount)
 		}else{
 			clickItem.value.orderCount = orderCount_pre
 			uni.$showMsg(data.data.msg)
 		}
 	}
 }
</script>

<style lang="scss">
.container{
	.header{
		padding: 4px;
		background-color: white;
		font-size: 12px;
	}
	.content{
		font-size: 13px;
		margin-top: 4px;
		.order{
			background-color: white;
			margin-top: 4px;
			.order-header{
				padding: 2px 4px;
				display: flex;
				justify-content: space-between;
			}
			.item{
				padding: 8px 4px 8px 12px;
				display: flex;
				justify-content: space-between;
				&:active{
					background-color: lightgray;
				}
			
			}
		}
	}
}
</style>
