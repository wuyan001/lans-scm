<template>
	<view class="container">
		<scroll-view scroll-y="true" :style="{height:scroll_height+'px'}">
			<view @click="selectOne(item)" class="item" :class="{'selected':item.id == cgId}"
				v-for="(item,i) in list_data " :key="i">
				<text>{{i+1}}.&ensp;</text>
				<text>{{item.nickname}}</text>
			</view>
		</scroll-view>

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
	const goodsId = ref()
	const list_data = ref([])
	const cgId = ref(-1)
	const scroll_height = ref(300)
	const userStore = useUserStore()
	const userinfo = userStore.userinfo
	onLoad((options) => {
		goodsId.value = options.goodsId
		cgId.value = options.cgId
		const systeminfo = uni.getSystemInfoSync()
		scroll_height.value = systeminfo.windowHeight - 40
		search()
	})
	onPullDownRefresh(() => {
		search(() => uni.stopPullDownRefresh())
	})
	const selectOne = (item) => {
		uni.$emit("changeCgId",item.id)
		uni.navigateBack()
		
	}
	const search = async (cb) => {
		const {
			data
		} = await uni.$http.get("xcx/info/role/queryZbCgy", {
			uid: userinfo.uid,
			goodsId: goodsId.value,
		})
		cb && cb()
		if (data.code == 200) {
			list_data.value = data.data
		} else {
			uni.$showMsg(data.msg)
		}

	}
</script>

<style lang="scss">
	.container {
		padding: 6px 8px;

		.item {
			padding: 6px 4px;
			font-size: 13px;
			background-color: #4f6c7a;
			color: white;
			margin-bottom: 6px;

			&:active {
				background-color: #394e58;
			}


		}

		.selected {
			background-color: #55aaff;
		}

	}
</style>