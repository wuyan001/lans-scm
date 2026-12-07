<template>
	<view class="container">
		<view class="segmented-date">
			<uni-segmented-control class="left" :current="index_date" :values="list_date" style-type="text"
				active-color="#4f6c7a" @clickItem="onDateCLick" />
			<picker mode="date" class="right" :end="time_tomorrow" :value="select_date" @change="bindDateChange">
				<view class="uni-input">{{select_date}}</view>
			</picker>
		</view>
		<view class="content" :style="{height:content_height+'px'}">
			<view class="left2">
				<view class="top">
					<view @click="onItemoptions(0)" :class="index_options == 0 ? 'tag-active' : 'tag'">订单金额</view>
					<view @click="onItemoptions(1)" :class="index_options == 1 ? 'tag-active' : 'tag'">交 付 率</view>
					<view @click="onItemoptions(2)" :class="index_options == 2 ? 'tag-active' : 'tag'">门 店 数</view>
				</view>
				<view class="bottom">
					<view @click="onItemorderby(0)" :class="index_orderby == 0 ? 'tag2-active' : 'tag2'">升序</view>
					<view @click="onItemorderby(1)" :class="index_orderby == 1 ? 'tag2-active' : 'tag2'">降序</view>
				</view>
			</view>
			<scroll-view class="right2" scroll-y="true" :style="{height:content_height+'px'}">
				<view class="header" v-if="list_data.length>0">
					<uni-row>
						<uni-col :span="16">订货总金额:{{pojo.orderSum}}</uni-col>
						<uni-col :span="8">交付总金额:{{pojo.actualSum}}</uni-col>
					</uni-row>
					<uni-row>
						<uni-col :span="16">门店数:{{pojo.mdCount}}</uni-col>
						<uni-col :span="8">品种数:{{pojo.pzCount}}</uni-col>
					</uni-row>
				</view>

				<view class="item" v-for="(item,index) in list_data" :key="index">
					<view class="title-container">
						<text class="title-left">{{index+1}}.{{item.goodsName}}</text>
						<text class="title-right">
							{{index_options == 0 ? '订单金额:'+item.sum : index_options == 1 ? '交付率:'+item.percentSumMatch : '门店数:'+item.mdCount}}</text>
					</view>
					<uni-row>
						<uni-col :span="8">订单量:{{item.orderCount}}{{item.unit}}</uni-col>
						<uni-col :span="8">实收量:{{item.actualCount}}{{item.unitWeight}}</uni-col>
						<uni-col :span="8">交付率:{{item.percentSumMatch}}</uni-col>
					</uni-row>
					<uni-row class="rowui">
						<uni-col :span="8">订单金额:{{item.sum}}</uni-col>
						<uni-col :span="8">派送金额:{{item.actualSum}}</uni-col>
						<uni-col :span="8">门店数:{{item.mdCount}}</uni-col>
					</uni-row>
				</view>

			</scroll-view>

		</view>

		<!-- 图片弹窗 -->
		<!-- 	<uni-popup ref="popup_img" type="center" background-color="#fff">
			<image class="pop_img" :src="url_img" mode="aspectFit"></image>
		</uni-popup> -->


	</view>
</template>

<script setup>
	import {
		ref,
		onMounted
	} from 'vue';
	import {
		timeformate_ymd,
		timeformate_yestory,
		timeformate_beforyestory,
		timeformate_ymd_tomorrow
	} from "@/utils/commonutils.js"
	import {
		useUserStore
	} from '@/stores/user'

	const userinfo = useUserStore().userinfo
	const content_height = ref()
	const time_today = timeformate_ymd()
	const time_yestody = timeformate_yestory()
	const time_yestodybefore = timeformate_beforyestory()
	const time_tomorrow = timeformate_ymd_tomorrow()
	const index_date = ref(0)
	const index_options = ref(0)
	const index_orderby = ref(1)
	const pojo = ref({})
	const list_data = ref([])
	// const popup_img = ref()

	const list_date = ['今日', '昨日', '前日']
	const select_date = ref(time_today)
	onMounted(() => {
		content_height.value = uni.getSystemInfoSync().windowHeight - 40
		onSearch()
	})
	const onSearch = async () => {
		const {
			data
		} = await uni.$http.get('xcx/pschart/queryPsTodayChart', {
			supplierId: userinfo.supplierId,
			plainTime: select_date.value
		})
		if (data.code == 200) {
			pojo.value = data.data
			list_data.value = data.data.list
			orderby()
		}

	}
	//进行排序
	const orderby = () => {

		if (index_orderby.value == 0) { //升序
			if (index_options.value == 0) { //订单金额
				list_data.value.sort((item1, item2) => item1.sum - item2.sum);
			} else if (index_options.value == 1) { //达成率
				list_data.value.sort((item1, item2) => item1.percentSumMatch - item2.percentSumMatch);
			} else if (index_options.value == 2) { //门店数
				list_data.value.sort((item1, item2) => item1.mdCount - item2.mdCount);
			}
		} else if (index_orderby.value == 1) { //降序
			if (index_options.value == 0) { //订单金额
				list_data.value.sort((item1, item2) => item2.sum - item1.sum);
			} else if (index_options.value == 1) { //达成率
				list_data.value.sort((item1, item2) => item2.percentSumMatch - item1.percentSumMatch);
			} else if (index_options.value == 2) { //门店数
				list_data.value.sort((item1, item2) => item2.mdCount - item1.mdCount);
			}
		}
	}
	const onDateCLick = (e) => {
		if (index_date.value !== e.currentIndex) {
			index_date.value = e.currentIndex
			if (e.currentIndex == 0) {
				select_date.value = time_today
			} else if (e.currentIndex == 1) {
				select_date.value = time_yestody
			} else if (e.currentIndex == 2) {
				select_date.value = time_yestodybefore
			}
		}
		onSearch()
	}
	const bindDateChange = (e) => {
		select_date.value = e.detail.value
		if (select_date.value == time_today) {
			index_date.value = 0
		} else if (select_date.value == time_yestody) {
			index_date.value = 1
		} else if (select_date.value == time_yestodybefore) {
			index_date.value = 2
		} else {
			index_date.value = -1
		}
		onSearch()
	}
	const onItemoptions = (index) => {
		index_options.value = index
		orderby()
	}
	const onItemorderby = (index) => {
		index_orderby.value = index
		orderby()
	}
	const url_img = ref("")
	// const showImg = (item) => {
	// 	if (item.image64) {
	// 		//去网络请求图片地址
	// 		uni.$http.get('xcx/mdchart/getItemById',{orderItemId:item.id}).then(res =>{
	// 			if(res.data.code == 200){
	// 				if(item.image64){
	// 					url_img.value = res.data.data.image64.replace(/[\r\n]/g, "");
	// 					popup_img.value.open()
	// 				}else{
	// 					uni.$showMsg("当前项没有验收图片")
	// 				}
	// 			}else{
	// 				uni.$showMsg(res.data.msg)
	// 			}
	// 		})
	// 	} else {
	// 		uni.$showMsg("当前项没有验收图片")
	// 	}
	// }
</script>

<style lang="scss">
	.container {

		.segmented-date {
			padding: 0px 8px;

			display: flex;
			justify-content: space-between;
			align-items: center;
			border-bottom: 1px lightgray solid;

			.left {
				flex-grow: 1;
			}

			.right {
				background-color: #fffef8;
				line-height: 34px;
				border-radius: 4px;
				padding: 0px 6px;
				margin-left: 8px;

			}
		}

		.content {
			display: flex;

			justify-content: space-between;

			.left2 {
				font-size: 12px;
				width: 40px;
				padding-top: 20px;
				display: flex;
				flex-direction: column;
				align-items: center;
				justify-content: space-between;
				background-color: rgb(238, 236, 234);

				.top {
					.tag {
						writing-mode: vertical-lr;
						text-orientation: upright;
						padding: 14px 4px;
						border: 1px #4f6c7a solid;
						margin-bottom: 20px;
						border-radius: 3px;

					}

					.tag-active {
						writing-mode: vertical-lr;
						text-orientation: upright;
						padding: 14px 4px;
						background-color: #4f6c7a;
						margin-bottom: 20px;
						border-radius: 3px;
						color: white;
					}
				}

				.bottom {
					.tag2 {
						margin-bottom: 20px;
						text-align: center;
						writing-mode: vertical-lr;
						text-orientation: upright;
						padding: 14px 4px;
						border: 1px #4f6c7a solid;
						margin-bottom: 20px;
						border-radius: 3px;
					}

					.tag2-active {
						writing-mode: vertical-lr;
						text-orientation: upright;
						padding: 14px 4px;
						text-align: center;
						background-color: #4f6c7a;
						margin-bottom: 20px;
						border-radius: 3px;
						color: white;
					}
				}



			}

			.right2 {
				flex: 1;
				font-size: 13px;
				padding-right: 8px;

				.header {
					background-color: white;
					margin: 6px 0px;
					border: 0.5px #4f6c7a solid;
					padding: 8px 8px 4px;
					border-radius: 8px;
					font-weight: bold;
				}

				.item {
					background-color: white;
					margin-bottom: 8px;
					padding: 8px 8px 4px;
					border-radius: 8px;


					.title-container {

						border-bottom: 1px lightgray solid;
						margin-bottom: 4px;
						display: flex;
						justify-content: space-between;

						.title-left {
							font-size: 15px;
							font-weight: bold;
						}

						.title-right {
							font-size: 12px;
							// border: 1px #fbb957 solid;

						}
					}



					::v-deep .uni-row {
						margin-bottom: 6px;
					}

					.image-title {
						// background-color: #fbb957;
						border: 1px #fbb957 solid;
						padding: 0px 12px;
						border-radius: 4px;
						color: #fbb957;


					}


				}
			}
		}

		.pop_img {
			width: 300px;
			height: 300px;
		}
	}
</style>