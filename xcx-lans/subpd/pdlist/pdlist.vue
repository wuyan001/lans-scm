<template>
	<view class="container">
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
		<view class="bottom">
			<button style="width: 96%; background-color:  #4f6c7a; color: white;"
				v-if="userinfo.roleType == RoleType.MD" type="default" @click="gotoDetail">创建盘点单</button>
		</view>
	</view>
</template>

<script setup>
	import {
		onShow,
		onPullDownRefresh
	} from '@dcloudio/uni-app'
	import {
		ref
	} from 'vue'
	import {
		RoleType,
		role_ckgly,
		role_jgzx
	} from '@/utils/commonutils';
	import {
		useUserStore
	} from '@/stores/user.js'
	import { role_csz, role_dkdhy, role_pszx } from '@/utils/commonutils';
	const userinfo = useUserStore().userinfo
	const scrollHeight = ref(300)
	const list_data = ref([])
	onShow(() => {
		scrollHeight.value = uni.getSystemInfoSync().windowHeight - 80
		onSearch()
	})
	onPullDownRefresh(() => {
		onSearch(() => uni.stopPullDownRefresh())
	})
	const onSearch = async (cb) => {
		const list_roleTags = userinfo.list_roleTags
		let url = ""
		if (list_roleTags.includes(role_dkdhy) || list_roleTags.includes(role_csz)) { //门店的盘点
			url = "xcx/pd/list?uid=" + userinfo.uid + "&mdId=" + userinfo.mdId
		} else if (list_roleTags.includes(role_pszx) || list_roleTags.includes(role_jgzx)) { //配送中心的盘点--加工中心
			url = "xcx/pdps/list?uid=" + userinfo.uid + "&enterpriseId=" + userinfo.enterpriseId
		} else if (list_roleTags.includes(role_ckgly)) { //仓库管理员---和加工中心配送中心一样
			url = "xcx/pdps/list?uid=" + userinfo.uid + "&enterpriseId=" + userinfo.enterpriseId
		}
		//  else if (list_roleTags.includes(role_pszx)) { //加工中心的盘点
		// 	url = "xcx/pdps/list?uid=" + userinfo.uid + "&enterpriseId=" + userinfo.enterpriseId
		// }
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


	const gotoDetail = () => {
		uni.navigateTo({
			url: "/subpd/pdcreate/pdcreate"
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
		height: 100vh;
		display: flex;
		flex-direction: column;
		position: relative;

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

		.bottom {
			position: absolute;
			width: 100%;
			margin-bottom: 4px;
			bottom: 0px;
			left: 0px;
		}
	}
</style>