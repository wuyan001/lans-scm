<template>
	<view class="container">
		<view class="header">
			<view class="row">
				<text class="label">领料单号：</text>
				<text>{{ order.code }}</text>
			</view>
			<view class="row">
				<text class="label">领料部门：</text>
				<text>{{ order.deptName }}</text>
			</view>
			<view class="row">
				<text class="label">创建时间：</text>
				<text>{{ order.createTime }}</text>
			</view>
			<view class="row">
				<text class="label">品类数量：</text>
				<text>{{ order.count }}</text>
			</view>
		</view>
		<view class="content">
			<uni-table ref="table" stripe emptyText="暂无更多数据">
				<uni-tr>
					<uni-th width="120">食材名称</uni-th>
					<uni-th width="70" align="center">单位</uni-th>
					<uni-th width="90" align="center">申请数量</uni-th>
				</uni-tr>
				<uni-tr v-for="(item, index) in order.list_items" :key="item.id" @row-click="clickRow(item)">
					<uni-td>{{ item.goodsName }}</uni-td>
					<uni-td align="center">{{ item.unit }}</uni-td>
					<uni-td align="center">{{ item.orderCount }}</uni-td>
				</uni-tr>
			</uni-table>
		</view>
		<!-- 申请数量输入对话框 -->
		<uni-popup ref="ordercountDialog" type="dialog">
			<uni-popup-dialog mode="input" :title="clickOrderItem?.goodsName + '申请量'"
				:value="clickOrderItem?.orderCount" placeholder="请输入申请数量"
				@confirm="countConfirmDialog"></uni-popup-dialog>
		</uni-popup>
	</view>
</template>

<script setup>
	import {
		onLoad
	} from '@dcloudio/uni-app'
	import {
		ref
	} from 'vue';
	const orderId = ref()
	const order = ref({
		list_items: []
	})
	onLoad((options) => {
		orderId.value = options.orderId
		onSearch()
	})
	const onSearch = async () => {
		const {
			data
		} = await uni.$http.get('xcx/pick/getById', {
			orderId: orderId.value
		})
		if (data.code == 200 && data.data) {
			order.value = data.data
			order.value.list_items = data.data.list_items || []
		} else {
			uni.$showMsg(data.msg)
		}
	}
	const ordercountDialog = ref()
	const clickOrderItem = ref()
	const clickRow = (item) => {
		//1.已出库的领料单不允许修改申请数量
		if (order.value.orderChukuId) {
			uni.$showMsg('该领料单已经出库，不允许修改')
			return
		}
		clickOrderItem.value = item
		ordercountDialog.value.open()
	}
	const countConfirmDialog = async (val) => {
		const orderCount = parseFloat(val)
		if (isNaN(orderCount) || orderCount < 0) {
			uni.$showMsg('请重新输入')
			return
		}
		const {
			data
		} = await uni.$http.post('xcx/pick/updateOrderItem', {
			id: clickOrderItem.value.id,
			orderCount: val
		})
		ordercountDialog.value.close()
		if (data.code == 200) {
			uni.$showMsg('已更新')
			onSearch()
		} else {
			uni.$showMsg(data.msg)
		}
	}
</script>

<style lang="scss">
	.container {
		min-height: 100vh;
		overflow-y: auto;

		.header {
			padding: 8px 12px;
			background-color: white;
			font-size: 13px;

			.row {
				display: flex;
				padding: 4px 0;

				.label {
					color: #4f6c7a;
				}
			}
		}

		.content {
			margin-top: 8px;

			.uni-table-td {
				border-bottom: none;
			}
		}
	}
</style>
