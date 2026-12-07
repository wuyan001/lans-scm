<template>
	<view class="container">
		<scroll-view class="header" scroll-x="true">
			<view @click="gotoDetail(itemck)" class="item-ck" v-for="(itemck,index) in list_ck" :key="index">
				<text class="ckname">{{itemck.inventoryName}}</text>
				<text class="ckcount">{{itemck.count_items}}</text>
			</view>
		</scroll-view>

		<view class="empty" v-if="list_data.length == 0 ">
			<text>暂无盘点单</text>
		</view>
		<scroll-view v-else scroll-y="true" :style="{maxHeight:scrollHeight+'px',marginTop:'20px'}">
			<view class="item" @click="gotoDetail2(item)" v-for="(item,i) in list_data " :key="i">
				<view class="title1">
					<text>单据编号:&nbsp;&nbsp;{{item.code}}</text>
					<view>
						盘点人:<text style="color: #fbb957;">{{item.pdUname}}</text>
					</view>
				</view>
				<view>
					<text>创建日期:&nbsp;&nbsp;{{item.createTime}}</text>
				</view>
				<view>
					<text class="tag">标记:&nbsp;&nbsp;{{item.tag}}</text>
				</view>
				<view class="title3">
					<text>盘点进度:&nbsp;&nbsp;</text>
					<progress active-color="#fbb957" font-size="13" stroke-width="3" :percent="item.percent_pd" />
					<text>{{item.countPd}}/{{item.count}}</text>
				</view>
			</view>
		</scroll-view>




	</view>
</template>

<script setup>
	import {
		onShow,
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	import {
		onMounted,
		ref
	} from "vue"
	import {
		useUserStore
	} from "@/stores/user.js"
	const userinfo = useUserStore().userinfo
	const scrollHeight = ref(300)
	const list_ck = ref([])
	const list_data = ref([])

	onShow(() => {
		scrollHeight.value = uni.getSystemInfoSync().windowHeight - 80
		onSearch()
	})

	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})

	const onSearch = async (cb) => {
		uni.$http.get("xcx/pdps/listInentoryPs", {
			uid: userinfo.uid,
			enterpriseId: userinfo.enterpriseId
		}).then(res => {
			if (res.data.code == 200) {
				list_ck.value = res.data.data
			}
		})

		let url = "xcx/pdps/list?uid=" + userinfo.uid + "&enterpriseId=" + userinfo.enterpriseId
		const {
			data
		} = await uni.$http.get(url)

		data.data.forEach(pd => {
			let percent_pd = (pd.countPd * 100 / pd.count).toFixed(1)
			pd.percent_pd = percent_pd
		})
		list_data.value = data.data.reverse()


		cb && cb()
	}

	const gotoDetail = (itemck) => {
		uni.navigateTo({
			url: "/subpd/pdcreate/pdcreate?inventoryId=" + itemck.id
		})
	}
	const gotoDetail2 = (pd) => {
		uni.navigateTo({
			url: "/subpd/pddetail/pddetail?pdId=" + pd.id + "&pdUid=" + pd.pdUid
		})
	}
</script>

<style lang="scss">
	.container {
		font-size: 13px;
		height: 100vh;
		display: flex;
		flex-direction: column;
		position: relative;

		.header {
			width: 100%;
			padding: 4px;
			white-space: nowrap;

			.item-ck {
				position: relative;
				width: 120px;
				margin-right: 20px;
				display: inline-block;
				height: 60px;
				border-radius: 9px;
				color: blue;
				background-color: lightgray;

				&:active {
					background-color: white;
				}

				.ckname {
					width: 100%;
					white-space: normal;
					word-break: break-all;
					overflow-wrap: break-word;
					position: absolute;
					left: 50%;
					top: 50%;
					transform: translate(-50%, -50%);

				}

				.ckcount {
					position: absolute;
					top: 0px;
					width: 18px;
					font-size: 10px;
					height: 18px;
					text-align: center;
					line-height: 18px;
					background-color: white;
					border-radius: 50%;
					right: 0px;

				}
			}
		}

		.empty {
			height: 100px;
			display: flex;
			justify-content: center;
			align-items: center;
		}

		.item {
			width: 90%;
			color: black;
			font-size: 12px;
			height: 76px;
			margin: 0px auto;
			border-radius: 6px;
			display: flex;
			flex-direction: column;
			justify-content: space-between;
			padding: 8px;
			margin-bottom: 8px;
			background-color: white;

			&:active {
				background-color: lightgray;
			}

			.title1 {
				display: flex;
				justify-content: space-between;
			}

			.tag {
				width: 100%;
				display: block;
				white-space: nowrap;
				text-overflow: ellipsis;
				overflow: hidden;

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
</style>