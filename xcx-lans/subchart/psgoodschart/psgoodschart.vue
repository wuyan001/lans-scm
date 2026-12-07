<template>
	<view class="container">
		<view class="headers">
			<div class="plainTime">
				<text style="width: 40px;">日期:&ensp;</text>
				<picker mode="date" class="right" :end="end_date2" :value="start_date" @change="changeStartDate">
					<view class="date-input">{{start_date}}</view>
				</picker>
				<text>&ensp;-&ensp;</text>
				<picker mode="date" class="right" :end="end_date2" :value="end_date" @change="changeEndDate">
					<view class="date-input">{{end_date}}</view>
				</picker>
			</div>
			<div class="right">
				<view style="margin-right: 20px;" @click="onItemorderby(0)"
					:class="index_orderby == 0 ? 'tag2-active' : 'tag2'">升序</view>
				<view @click="onItemorderby(1)" :class="index_orderby == 1 ? 'tag2-active' : 'tag2'">降序</view>
			</div>

		</view>
		<view class="content" :style="{height:content_height+'px'}">
			<view class="left">
				<view @click="onItemoptions(0)" :class="index_options == 0 ? 'tag-active' : 'tag'">订货金额</view>
				<view @click="onItemoptions(1)" :class="index_options == 1 ? 'tag-active' : 'tag'">门店数</view>
				<view @click="onItemoptions(2)" :class="index_options == 2 ? 'tag-active' : 'tag'">订货次数</view>

			</view>
			<scroll-view class="right" scroll-y="true" :style="{height:content_height+'px'}">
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
				<view class="item" v-for="(item,index) in list_data" :key="index" @click="gotopage(item)">
					<view class="title-container">
						<text class="title-left">{{index+1}}.{{item.goodsName}}</text>
						<text class="title-right">
							{{index_options == 0 ? '订货金额:'+item.orderAmount :  index_options == 1 ?'门店数:'+item.mdCount :'订货次数:'+item.dhCount}}</text>
					</view>
					<uni-row>
						<uni-col :span="8">订货数量:{{item.orderCount}}</uni-col>
						<uni-col :span="8">交付数量:{{item.actualCount}}</uni-col>
						<uni-col :span="8">门店数:{{item.mdCount}}</uni-col>
					</uni-row>
					<uni-row class="rowui">
						<uni-col :span="8">订货金额:{{item.orderAmount}}</uni-col>
						<uni-col :span="8">交付金额:{{item.actualAmount}}</uni-col>
						<uni-col :span="8">订货次数:{{item.dhCount}}</uni-col>
					</uni-row>
				</view>

			</scroll-view>
		</view>
	</view>
</template>

<script setup>
	import {
		onMounted,
		ref
	} from "vue"
	import {
		getStartAndEndOfWeek
	} from "@/utils/commonutils.js"
	import {
		useUserStore
	} from "@/stores/user";
	const weekDates = getStartAndEndOfWeek();
	const start_date = ref(weekDates.startOfWeek)
	const end_date = ref(weekDates.endOfWeek)
	const end_date2 = weekDates.endOfWeek
	const userinfo = useUserStore().userinfo
	const index_orderby = ref(1)
	const index_options = ref(0)
	const content_height = ref()
	const list_data = ref([])
	const pojo = ref({})
	onMounted(() => {
		content_height.value = uni.getSystemInfoSync().windowHeight - 40
		onSearch()
	})
	const onSearch = async () => {
		const {
			data
		} = await uni.$http.get('xcx/psgoodschart/queryGoodsList', {
			startTime: start_date.value,
			endTime: end_date.value,
			supplierId: userinfo.supplierId
		})
		// list_data.value = data.data
		pojo.value = data.data
		list_data.value = data.data.list
		orderby()
	}
	const gotopage = (item) => {
		let json_item = JSON.stringify(item)
		console.log(json_item)
		// +"&item="+json_item
		let url_options = "?startTime=" + start_date.value + "&endTime=" + end_date.value + "&item=" + json_item
		uni.navigateTo({
			url: '/subchart/mdgoodsdetail/mdgoodsdetail' + url_options
		})
	}
	//进行排序
	const orderby = () => {
		if (index_options.value == 0) { //订货金额
			if (index_orderby.value == 0) { //升序
				list_data.value.sort((item1, item2) => item1.orderAmount - item2.orderAmount);
			} else if (index_orderby.value == 1) { //降序
				list_data.value.sort((item1, item2) => item2.orderAmount - item1.orderAmount);
			}
		} else if (index_options.value == 1) { //门店数
			if (index_orderby.value == 0) { //升序
				list_data.value.sort((item1, item2) => item1.mdCount - item2.mdCount);
			} else if (index_orderby.value == 1) { //降序
				list_data.value.sort((item1, item2) => item2.mdCount - item1.mdCount);
			}
		} else if (index_options.value == 2) { //订货次数
			if (index_orderby.value == 0) { //升序
				list_data.value.sort((item1, item2) => item1.dhCount - item2.dhCount);
			} else if (index_orderby.value == 1) { //降序
				list_data.value.sort((item1, item2) => item2.dhCount - item1.dhCount);
			}
		}
	}
	const changeStartDate = (e) => {
		start_date.value = e.detail.value
	}
	const changeEndDate = (e) => {
		end_date.value = e.detail.value
		onSearch()
	}
	const onItemorderby = (index) => {
		index_orderby.value = index
		orderby()
	}
	const onItemoptions = (index) => {
		index_options.value = index
		orderby()
	}
</script>

<style lang="scss">
	.container {
		padding: 4px 4px 0px;

		.headers {
			display: flex;
			justify-content: space-between;
			align-items: center;
			background-color: white;
			padding-bottom: 4px;


			.plainTime {
				display: flex;
				align-items: center;
				font-size: 13px;

				.date-input {
					border: 1px gainsboro solid;
					padding: 2px 8px;
				}
			}

			.right {
				font-size: 12px;
				color: red;
				display: flex;

				.tag2 {
					text-align: center;
					padding: 2px 14px;
					border: 1px #4f6c7a solid;
					border-radius: 3px;
				}

				.tag2-active {
					padding: 2px 14px;
					text-align: center;
					background-color: #4f6c7a;
					border-radius: 3px;
					color: white;
				}
			}
		}

		.content {
			display: flex;

			.left {
				font-size: 12px;
				width: 40px;
				display: flex;
				flex-direction: column;
				align-items: center;
				justify-content: center;
				background-color: rgb(238, 236, 234);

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

			.right {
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
	}
</style>