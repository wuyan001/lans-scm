<template>
	<view class="container">
		<view class="raido-title">
			<label class="radio" @click="changeAll">
				<checkbox style="transform:scale(0.7)" :checked="cball" /><text>全选</text>
			</label>
		</view>
		<scroll-view scroll-y="true" :style="{height:scroll_height+'px'}">

			<view class="item" v-for="(item,i) in list_data " :key="i">
				<view class="left">
					<checkbox @click="checkItem(item)" style="transform:scale(0.7)" :checked="item.checked" />
				</view>
				<view class="right" @click="checkItem(item)">
					<uni-row>
						<uni-col :span="6">
							{{item.goodsName}}
						</uni-col>
						<uni-col :span="6">
							<text v-if="item.xyItem == null">未开始</text>
							<text v-else-if="item.xyItem && item.xyItem.bidDate">询价完成</text>
							<text v-else-if="item.xyItem && item.xyItem.bidDate == null">询价中</text>
						</uni-col>
						<uni-col :span="6">
							<text class="tabbt"
								@click.stop="gotopage(item,'/subpkg/gyslist/gyslist?goodsId='+item.goodsId+'&supplierIds='+item.list_supplierIds)">供应商({{item.list_supplierIds.length || 0}})</text>
						</uni-col>
						<uni-col :span="6">
							<text class="tabbt"
								@click.stop="gotopage(item,'/subpkg/cglist/cglist?goodsId='+item.goodsId+'&cgId='+item.cgId)">采购员({{item.cgId ? '1':'无' }})</text>
						</uni-col>
					</uni-row>
					<uni-row class="uni-rows" v-if="item.xyItem && item.xyItem.bidDate">
						<uni-col :span="12">{{item.xyItem?.supplierName || ''}}</uni-col>
						<uni-col :span="12">单价:{{item.xyItem?.goodsPrice||''}}</uni-col>
					</uni-row>
					<uni-row>
						<uni-col :span="12">订货量:{{item.orderCount}}</uni-col>
						<uni-col :span="12">询价量:{{item.xyItem?.orderCount||''}}</uni-col>
					</uni-row>

				</view>

			</view>



		</scroll-view>
		<view class="container-bottom">

			<view class="left" @click="publishXj">发布询价</view>
			<view class="right" @click="generatePurchaseOrder">生成采购单</view>
		</view>
	</view>
</template>

<script setup>
	import {
		onLoad,
		onUnload,
		onShow,
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	import {
		ref
	} from 'vue'
	import {
		useUserStore
	} from '@/stores/user.js'
	var plainTime = ''
	const userStore = useUserStore()
	const userinfo = userStore.userinfo
	const list_data = ref([])
	const scroll_height = ref(300)
	const selectItem = ref({})
	var exterpurchase = false
	var handler = ref(false)
	var dailyXj = ref(false)
	onLoad((options) => {
		plainTime = options.plainTime
		exterpurchase = options.exterpurchase
		handler.value = options.handler == "true"
		dailyXj.value = options.dailyXj == "true"
		uni.setNavigationBarTitle({
			title: options.plainTime
		})

		const systeminfo = uni.getSystemInfoSync()
		scroll_height.value = systeminfo.windowHeight - 120

		search()
	})
	const search = async (cb) => {
		const {
			data
		} = await uni.$http.get("xcx/cg/listDailyXjItems", {
			uid: userinfo.uid,
			plainTime: plainTime,
		})
		cb && cb()
		if (data.code == 200) {
			console.log(data.data)
			list_data.value = data.data
		} else {
			uni.$showMsg(data.msg)
		}

	}
	const gotopage = (item, url) => {
		selectItem.value = item
		uni.navigateTo({
			url: url
		})
	}
	onShow(() => {
		uni.$once("changeCgId", (cgId) => {
			selectItem.value.cgId = cgId
		})
		uni.$once("changeSupplierIds", (supplierIds) => {
			selectItem.value.list_supplierIds = supplierIds
		})
	})
	onUnload(() => {
		uni.$off()
	})
	const publishXj =  () => {
		//将选中的筛选出来
		const list_result = list_data.value.filter(item => item.checked)
		if (list_result.length == 0) {
			return uni.$showMsg('请先选择询价货品')
		}
		//检查是否符合条件
		const list_error = list_result.filter(item => item.cgId == 0 || item.list_supplierIds.length == 0)
		if (list_error.length > 0) {
			return uni.$showMsg('有货品没有供应商或者采购员,请先绑定')
		}
		uni.showModal({
			content:'请确保各机构已下单完成!',
			success(res){
				if (res.confirm) {
					publishXjOrder(list_result)
				}
			}
		})
	}
	const publishXjOrder = async(list_result)=>{
		
		//将选中的筛选出来
		// const list_result = list_data.value.filter(item => item.checked)
		// if (list_result.length == 0) {
		// 	return uni.$showMsg('请先选择询价货品')
		// }
		// //检查是否符合条件
		// const list_error = list_result.filter(item => item.cgId == 0 || item.list_supplierIds.length == 0)
		// if (list_error.length > 0) {
		// 	uni.$showMsg('有货品没有供应商或者采购员,请先绑定')
		// } else {
			const url = "xcx/xy/createXjOrder?uid=" + userinfo.uid + "&plainTime=" + plainTime
			const res = await uni.$http.post(url, list_result)
			if (res.data.code == 200) {
				uni.$showMsg('发布成功')
				search()
		
			} else {
				uni.$showMsg(res.data.msg)
			}
		// }
	}
	const cball = ref(false)
	const changeAll = () => {
		cball.value = !cball.value
		list_data.value.forEach(item => {
			item.checked = cball.value
		})
	}
	const checkItem = (item) => {
		item.checked = !item.checked
		//判断是否都选中了
		var checked_false = list_data.value.findIndex(ii => !ii.checked)
		cball.value = checked_false == -1
	}
	const generatePurchaseOrder = () => {
		//将选中的筛选出来
		// const list_result = list_data.value.filter(item => item.checked)
		// if (list_result.length == 0) {
		// 	return uni.$showMsg('请选择要生成采购单的货品')
		// }
		//检查是否符合条件
		const list_error = list_data.value.filter(item => item.xyItem == null || item.xyItem.bidDate == null)
		if (list_error.length > 0) {
			uni.$showMsg('有货品未完成询价,请先完成询价再提交')
		} else {
			uni.showModal({
				content: '确认生成采购单吗',
				success(res) {
					if (res.confirm) {
						changeSupplierByXj(list_data.value)
					}
				}

			})
		}




	}
	const changeSupplierByXj = async (list_result) => {

		const url = "xcx/xy/changeSupplierByXj"
		const res = await uni.$http.post(url, list_result)
		if (res.data.code == 200) {
			//跳转到下一个页面
			uni.navigateTo({
				url: '/subpkg/pssupplierlist/pssupplierlist?&plainTime=' + plainTime +
					"&exterpurchase=" + exterpurchase + "&handler=" + handler.value + "&dailyXj=" +
					dailyXj.value
			})
		} else {
			uni.$showMsg(res.data.msg)
		}
	}
</script>

<style lang="scss">
	.container {
		padding: 8px 0px;

		.raido-title {
			font-size: 13px;
			margin-bottom: 8px;
		}




		.item {
			display: flex;
			align-items: center;

			.left {}

			.right {
				flex: 1;
				padding: 4px 6px;
				font-size: 13px;
				// padding: 4px 0px;
				border-bottom: 1px darkgray solid;

				.tabbt {
					padding: 2px 4px;
					font-size: 10px;
					border: 1px darkgray solid;

					&:active {
						background-color: darkgray;
					}
				}
			}
		}

		.container-bottom {
			width: 100%;
			position: absolute;
			bottom: 0;
			display: flex;
			height: 38px;
			line-height: 38px;
			overflow: hidden;
			font-size: 14px;
			text-align: center;
			background-color: #4f6c7a;
			border: 1px darkgray solid;
			align-items: center;
			color: white;
			z-index: 100;

			.left {
				flex: 1;
				border-right: 1px darkgray solid;

				&:active {
					color: #fbb957;
				}
			}

			.right {
				flex: 1;

				&:active {
					color: #fbb957;
				}
			}

		}

		:deep(.uni-row) {
			margin-bottom: 4px;
		}
	}
</style>