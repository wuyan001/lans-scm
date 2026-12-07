<template>
	<view class="container">
		<view class="header">
		   <uni-collapse>
		   	<uni-collapse-item :title="collTitle">
				<view class="dateformat">
					<text>收货日期：</text>
					<picker mode="date" :value="picker_time" @change="dateChange">
						<text>{{picker_time}}</text>
					</picker>
				</view>
				<view  class="dateformat">
					<text>收货时间：</text>
					<radio-group @change="radioChange">
						<label>
							<radio style="transform:scale(0.7)" value="1"   :checked="ampm === '上午'" /> 上午
						</label>
						<label>
							<radio style="transform:scale(0.7)" value="2" :checked="ampm === '下午'"/> 下午
						</label>
					</radio-group>
					
					<button type="default" plain="true" @click="updatePlainTime"  size="mini">更改</button>
				</view>
		   	</uni-collapse-item>
		   
		   </uni-collapse>
		</view>
		<view class="content">
			<uni-table ref="table"  stripe emptyText="暂无更多数据">
				<uni-tr>
					<uni-th width="90" >食材名称</uni-th>
					<uni-th width="75" align="center">单位</uni-th>
					<uni-th width="75" align="center">单价</uni-th>
					<uni-th width="75" align="center">数量</uni-th>
					<uni-th width="75" align="center">金额</uni-th>
				</uni-tr>
				<uni-tr v-for="(item, index) in order.list_items" :key="index" @row-click="clickRow(item)">
					<uni-td>{{ item.goodsName }}</uni-td>
					<uni-td align="center">{{ item.unit }}</uni-td>
					<uni-td align="center">
						{{ item.goodsPrice }}
					</uni-td>
					<uni-td align="center">{{ item.orderCount }}</uni-td>
					<uni-td align="center">{{ item.sum }}</uni-td>
				</uni-tr>
			</uni-table>
		</view>
		<!-- 价格输入对话框 -->
		<uni-popup ref="ordercountDialog" type="dialog">
			<uni-popup-dialog   mode="input"   :title="clickOrderItem?.goodsName+'订单量'"  :value="clickOrderItem?.orderCount" placeholder="请输入订单量"
				@confirm="countConfirmDialog"></uni-popup-dialog>
		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onLoad
	} from '@dcloudio/uni-app'
	import {
		ref,computed
	} from 'vue';
	import { OrderItemState } from '@/utils/commonutils';
	const orderId = ref()
	const order = ref([])
	onLoad((options) => {
		orderId.value = options.orderId
		onSearch()
	})
	const onSearch = async () => {
		const {data} = await uni.$http.get('mobile/order/findById',{orderId:orderId.value})
		order.value = data.data
		let plaint_time =  order.value.plainTime.split(" ")
		picker_time.value =plaint_time[0]
		ampm.value = plaint_time[1] == '09:00:00' ? '上午' : '下午'
		uni.setNavigationBarTitle({
			title:data.data.code
		})
	}
	const ordercountDialog = ref()
	const picker_time = ref()
	
	const clickOrderItem = ref()
	const clickRow = (item)=>{
		//1.先判断状态是否已下发电子秤
		if(item.state == OrderItemState.WEIGHTDJ || item.state == OrderItemState.WEIGHTBACKDJ){
			 uni.$showMsg('订单已经下发，不允许修改')
		}else{
			clickOrderItem.value = item
			ordercountDialog.value.open()
		}
	}
	const countConfirmDialog =async (val)=>{
		if(isNaN(parseFloat(val))){
			uni.$showMsg('请重新输入')
		}else{
		const orderCount_pre = clickOrderItem.value.orderCount
		clickOrderItem.value.orderCount = val
	    //判断是否是零
		 const { data} = await uni.$http.post('xcx/orderitem/updateOrderItem',clickOrderItem.value)
			if(data.code == 200){
				if(parseFloat(val) == 0 ){
					const index = list_data.value.list_items.findIndex(bean => bean.id == clickOrderItem.value.id)
					list_data.value.list_items.splice(index,1)
				}else{
					//重新计算金额
					var sum = (clickOrderItem.value.orderCount * clickOrderItem.value.goodsPrice).toFixed(1)
					clickOrderItem.value.sum = sum
					uni.$showMsg('已更新')
				}
				ordercountDialog.value.close()
			}else{
				clickOrderItem.value.orderCount = orderCount_pre
				uni.$showMsg(data.data.msg)
			}
		}
	}

	const ampm = ref('')
	const collTitle = computed(() => {
		return '到货日期：' + picker_time.value + '●' + ampm.value
	})
	const radioChange = (evt)=>{
		let time_ampm = evt.detail.value
		if(evt.detail.value == 1){
			ampm.value = '上午'
		}else if(evt.detail.value == 2){
			ampm.value = '下午'
		}
	}
	const dateChange = (e) => {
		picker_time.value = e.detail.value
		
	}
	const updatePlainTime = ()=>{
		//1.判断订单中是否有已经下发的单据--有的话,阻止
	let hasweight = 	order.value.list_items.some(item => {
			return item.state == OrderItemState.WEIGHTDJ || item.state == OrderItemState.WEIGHTBACKDJ
		})
	if(hasweight)	return uni.$showMsg('有详单已下发,不允许修改到货日期')
		let time = ampm.value == '上午' ? '09:00:00' : '15:00:00'
		let plainTime = picker_time.value +" "+time
		if(plainTime == order.value.plainTime){
			uni.$showMsg('时间没有修改,请重新选择!')
		}else{
			//1.修改时间
	      uni.$http.get('xcx/orderitem/updatePlainTime',{plainTime:plainTime,orderId:order.value.id}).then(res =>{
			  console.log(res)
		  })
				
		}
	}
</script>

<style lang="scss">
 .container{
	 height: 100vh;
	 overflow-y: auto;
	 .header{
	     .dateformat{
			 padding: 6px 15px;
			 display: flex;
			 align-items: center;
			 text{
				 margin-right: 20px;
			 }
		 }
	 }
	 .content{
		 .uni-table-td {
		 	border-bottom: none;
		 }
	 }
 }
</style>