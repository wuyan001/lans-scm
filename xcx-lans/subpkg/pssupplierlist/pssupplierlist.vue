<template>
	<view class="container">
		<view class="list">
			<view class="raido-title">
				<label class="radio" @click="changeAll">
					<checkbox :disabled="handler" style="transform:scale(0.7)" :checked="cball" /><text>全选</text>
				</label>
			</view>
			<scroll-view scroll-y="true" :style="{height:scroll_height+'px'}">
				<view class="item" v-for="(item,i) in list_data " :key="i">
					<view class="titles">
						<view class="left">
							<checkbox :disabled="handler || item.supplierId ==0" @click="checkItem(item)"
								style="transform:scale(0.7)" :checked="item.checked" />
							<!-- 		<label>
								<checkbox :disabled="item.state == '1' || item.supplierId == 0 " @click="checkItem(item)" style="transform:scale(0.7)" :checked="item.checked" />
							</label> -->
						</view>
						<!-- <view class="right" @click="gotoDetail(item)" @longpress="gotopipei(item)"> -->
						<view class="right" @click="gotopipei(item)" @longpress="gotoDetail(item)">
							<view class="title1">
								<view>
									<text>供应商名称:&nbsp;&nbsp;</text>
									<text style="color: black; font-weight: bold;">{{item.supplierName}}</text>
								</view>
							</view>
							<view>
								<text>派送时间: </text>
								<text>{{item.ampm}}</text>
							</view>
							<view>服务门店数:&nbsp;&nbsp;{{item.count_md}}</view>
							<view class="title2">
								<text>供应品种数:&nbsp;&nbsp;{{item.count_orderitem}}</text>

							</view>
							<view class="title3">
								<view>
									<text>金额(¥):&nbsp;&nbsp;</text>
									<text>{{item.sum}}</text>
								</view>
								<view v-if="!handler">
									<text style="color: red;">未处理</text>
								</view>


							</view>

						</view>
					</view>
				</view>
			</scroll-view>
		</view>
		<view class="bottom">
			<button type="primary" style="background-color: #4f6c7a; width: 96%;" :disabled="is_role_cg" @click="submit">生成采购单</button>

		</view>
	</view>
</template>

<script setup>
	import {
		onLoad,
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	import {
		ref
	} from 'vue'
	import {
		useUserStore
	} from '@/stores/user.js'
import { RoleType } from '../../utils/commonutils';
	var plainTime = ''
	var exterpurchase = false
	var handler = ref(false)
	var dailyXj = ref(false)
	const userStore = useUserStore()
	const userinfo = userStore.userinfo
	const list_data = ref([])
	const cball = ref(false)
	const scroll_height = ref(300)
	onLoad((options) => {
		plainTime = options.plainTime
		exterpurchase = options.exterpurchase
		handler.value = options.handler  == "true"
		dailyXj.value = options.dailyXj == "true"
		uni.setNavigationBarTitle({
			title: options.plainTime
		})

		const systeminfo = uni.getSystemInfoSync()
		scroll_height.value = systeminfo.windowHeight - 120

		search()
	})
	onPullDownRefresh(() => {
		search(() => uni.stopPullDownRefresh())
	})
	const is_role_cg = ref(false)
	const search = async (cb) => {
		const {
			data
		} = await uni.$http.get("xcx/cg/listIdelReceiptByDatePs", {
			uid: userinfo.uid,
			plainTime: plainTime,
			exterpurchase,
			handler:handler.value,
			dailyXj:dailyXj.value
		})
		cb && cb()
		if (data.code == 200) {
			data.data.forEach(item => {
				item.ampm = item.plainTime.includes('09:00:00') ? '上午' : '下午'
			})
			list_data.value = data.data
		} else {
			uni.$showMsg(data.msg)
		}

	}
	const gotoDetail = (item) => {
		uni.navigateTo({
			url: '/subpkg/pssupplierdategoods/pssupplierdategoods?supplierId2=' + item.supplierId + '&plainTime=' +
				item.plainTime +'&supplierName='+item.supplierName+'&exterpurchase='+exterpurchase
				+'&handler='+handler.value
				+'&dailyXj='+dailyXj.value
		})
	}
	const gotopipei = (item)=>{
		uni.navigateTo({
			url: '/subpkg/pspipeisupplier/pspipeisupplier?plainTime=' + plainTime+
			"&exterpurchase="+exterpurchase+
			"&handler="+handler.value+
			"&dailyXj="+dailyXj.value+
			"&supplierId2="+item.supplierId

		})
	}

	const changeAll = () => {
		if(handler.value) return
		cball.value = !cball.value
		// console.log(list_data.value)
		// list_data.value.filter(item => item.state == '2' && item.supplierId != 0).forEach(item => item.checked = cball.value)
	
	  list_data.value.forEach(item =>{
		  if(item.supplierId > 0){
			  item.checked = cball.value
		  }
	  })
	
	
	}
	const checkItem = (item) => {
		item.checked = !item.checked
		//判断是否都选中了
		var checked_false = list_data.value.findIndex(ii => !ii.checked)
		cball.value = checked_false == -1
	}
	const submit =  () => {
		uni.showModal({
			title: '注意',
			content: '确认将单据下发到电子秤吗？',
			success: function(res) {
				if (res.confirm) {
					submitOrder()
				} else if (res.cancel) {
					console.log('用户点击取消');
				}
			}
		})

		


	}
	const submitOrder =async ()=>{
		var list_checked = list_data.value.filter(item => item.checked)
		if (list_checked.length == 0) return uni.$showMsg('请选择单据')
		
		const {
			data
		} = await uni.$http.post('mobile/order/generateWeightordersPs?&uid=' +
			userStore.userinfo.uid+"&dailyXj="+dailyXj.value, list_checked)
		if (data.code == 200) {
			uni.$showMsg('已下发')
			// search()
			//退回到上个页面
			uni.navigateBack()
		} else {
			uni.$showMsg(data.msg)
		}
	}
</script>

<style lang="scss">
	.container {
		height: 100vh;
		box-sizing: border-box;
		padding: 14px 6px;
		display: flex;
		flex-direction: column;

		.list {
			flex: 1;
			overflow: auto;

			.raido-title {
				font-size: 13px;
				margin-bottom: 8px;
			}

			.item {
				// color: white;
				font-size: 14px;
				height: 100px;
				border-radius: 6px;
				display: flex;
				flex-direction: column;
				justify-content: space-between;
				padding: 8px;
				margin-bottom: 12px;
				border-bottom: 0.5px lightgray solid;
				// background-image: linear-gradient(to right, rgb(42, 70, 179), rgb(80, 244, 247));

				&:active {
					// background-image: linear-gradient(to right, rgb(28, 55, 162), rgb(80, 244, 247));
				}

				.titles {
					display: flex;
					align-items: center;
					height: 100%;

					.left {
						height: 100%;
						display: flex;
						padding-right: 4px;
						flex-direction: column;
						justify-content: center;

					}

					.right {
						flex: 1;
						display: flex;
						flex-direction: column;
						justify-content: space-between;

						.title1 {
							display: flex;
							justify-content: space-between;
						}

						.title2 {
							display: flex;
							justify-content: space-between;
						}

						.title3 {
							display: flex;
							justify-content: space-between;

							.statecolor {
								color: red;

								&.closed {
									color: gray;
								}
							}

						}
					}
				}
			}
		}


		.bottom {}

	}
</style>