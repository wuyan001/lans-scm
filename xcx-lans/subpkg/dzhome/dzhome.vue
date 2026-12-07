<template>
	<view class="container">
		<van-tabs :ellipsis="false" :active="tab_index" ref="tabref" color="#00f" @change="changtab">
			<van-tab title="原始单据"></van-tab>
			<van-tab title="核对单据"></van-tab>
			<van-tab title="差异单据"></van-tab>
		</van-tabs>
		<view class="list">
		
			<scroll-view scroll-y="true" :style="{height: wh + 'px'}">
				<view class="item" v-for="(item,i) in list_data " :key="i">
					<view class="right" @click="gotoDetail(item)">
						<view class="title1">
							<!--  -->
							<text>单据编号:&nbsp;&nbsp;{{item.code}}</text>
							<text>{{item.djTitle}}</text>
						</view>
						<view class="title2 plainTime">
							<text>送货日期:&nbsp;&nbsp;{{item.plainTime}}</text>
						</view>
						<view class="title2 ">
							<text>单据来源:&nbsp;&nbsp;验收入库单</text>
						</view>
						<view class="title2">
							<text>品种数量:&nbsp;&nbsp;{{item.count}}</text>
							<view class="titlesub2">
								<text>金额&nbsp;</text>
								<text class="money">¥{{item.sum}}</text>
							</view>

						</view>

						<view class="title3" v-if="tab_index == 0">
							<text>核对进度:&nbsp;&nbsp;</text>
							<progress active-color="#fbb957" font-size="13" stroke-width="3"
								:percent="item.percent_hd" />
							<text>{{item.count_dz_hd}}/{{item.count}}</text>
						</view>
						<view class="title3">
							<text>差异数量:&nbsp;&nbsp;</text>
							<text>{{getCyCount(item)}}</text>
						<!-- 	<progress active-color="#fbb957" font-size="13" stroke-width="3"
								:percent="item.percent_cy" />
							<text>{{item.count_dz_cy}}/{{item.count}}</text> -->
						</view>
					</view>
				</view>
			</scroll-view>
		</view>
	</view>
</template>

<script setup>
	import {
		ref
	} from 'vue';
	import {
		useUserStore
	} from '@/stores/user';
	import {
		onPullDownRefresh,
		onLoad,
		onShow
	} from '@dcloudio/uni-app'
	const userinfo = useUserStore().userinfo
	const list_data = ref()
	const list_data_all = ref()
	onLoad(() => {
		const sysInfo = uni.getSystemInfoSync()
		wh.value = sysInfo.windowHeight - 80
	})
	onShow(() => {
		onSearch()
	})

	const onSearch = async (cb) => {
		const {
			data
		} = await uni.$http.get('xcx/dz/listDzOrgORders', {
			uid: userinfo.uid
		})
		data.data.forEach(order => {
			let count = parseInt(order.count)
			if (count != 0) {
				let percent_hd = (order.count_dz_hd * 100 / count).toFixed(1)
				let percent_cy = (order.count_dz_cy * 100 / count).toFixed(1)
				order.percent_hd = percent_hd
				order.percent_cy = percent_cy
			}
		})
		list_data_all.value = data.data
		//设置页面数据
		changeListData()
		cb && cb()

	}
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
	const wh = ref()

	const cball = ref(false)
	const changeAll = () => {
		cball.value = !cball.value
		list_data.value.forEach(item => item.checked = cball.value)
	}
	const checkItem = (item) => {
		item.checked = !item.checked
		//判断是否都选中了
		var checked_false = list_data.value.findIndex(ii => !ii.checked)
		cball.value = checked_false == -1
	}
	const gotoDetail = (item) => {
		if(tab_index.value == 0 || tab_index.value == 1){
			uni.navigateTo({
				url: '/subpkg/dzorderdetail/dzorderdetail?orderId=' + item.id
			})
		}else if(tab_index.value == 2){
			uni.navigateTo({
				url: '/subpkg/dzcydetail/dzcydetail?orderId=' + item.id
			})
		}
	
	}

	const tab_index = ref(0)
	const changtab = (e) => {
		tab_index.value = e.detail.index
		changeListData()

	}
	const changeListData = () => {
		if (tab_index.value == 0) { //对账池
			list_data.value = list_data_all.value.filter(item => item.count_dz_hd != item.count)
		} else if (tab_index.value == 1) { //已核对
			list_data.value = list_data_all.value.filter(item => item.count_dz_hd == item.count)
		} else if (tab_index.value == 2) { //有差异
			list_data.value = list_data_all.value.filter(item => (parseInt(item.count_dz_cy_all) > 0))
		} 
	}
	const getCyCount = (item) => {
		if (tab_index.value == 0 || tab_index.value == 1) { //对账池,已核对
		   return item.count_dz_cy
		}  else if (tab_index.value == 2) { //有差异
			return item.count_dz_cy_all
		} 
	}
</script>

<style lang="scss">
	.container {
		display: flex;
		padding: 8px 10px;
		height: 100vh;
		background-color: #eff0f1;
		box-sizing: border-box;
		flex-direction: column;
		position: relative;

		.list {
			flex: 1;
			overflow: auto;
			margin-bottom: 10px;
			margin-top: 12px;

		

			.item {
				overflow-y: auto;
				margin-top: 4px;
				margin: 0px auto;
				display: flex;
				align-items: center;
				margin-bottom: 12px;

				.right {

					color: black;
					font-size: 12px;
					border-radius: 6px;
					width: 100%;
					display: flex;
					flex-direction: column;
					justify-content: space-between;
					padding: 8px;
					background-color: white;
					// background-image: linear-gradient(to right, rgb(42, 70, 179), rgb(80, 244, 247));

					&:active {
						background-color: lightgray;
						// background-image: linear-gradient(to right, rgb(28, 55, 162), rgb(80, 244, 247));
					}

					.title1 {
						display: flex;
						justify-content: space-between;
					}

					.title2 {
						display: flex;
						justify-content: space-between;

						.titlesub2 {
							.money {
								font-weight: 700;
							}
						}
					}

					.plainTime {
						color: red;
					}

					.title3 {
						display: flex;
						align-items: center;

						progress {
							flex: 1;
							display: inline-block;
							margin-right: 4px;
						}
					}
				}

			}
		}





		.bottom {
			width: 100%;
			position: absolute;
			left: 0;
			bottom: 0;
			height: 50px;
		}
	}
</style>