<template>
	<view class="container">
		<scroll-view scroll-y="true" :style="{height:scroll_height+'px'}">
			<view @click="selectOne(item)" :class="{'select':list_select.includes(item.id)}" class="item"
				v-for="(item,i) in list_data " :key="i">
				<text>{{i+1}}.&ensp;</text>
				<text>{{item.supplierName}}</text>
			</view>
		</scroll-view>
		<view class="container-bottom" @click="sure">
			<view>确定</view>
		</view>
	</view>
</template>

<script setup>
	import {
		onShow,
		onUnload,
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
	const scroll_height = ref(300)
	const userStore = useUserStore()
	const userinfo = userStore.userinfo
	const list_select = ref([])
	onLoad((options) => {
		goodsId.value = options.goodsId
		const transform_supplierIds =  options.supplierIds
		if(transform_supplierIds){
			list_select.value = transform_supplierIds.split(',').map(Number)
		}
		
		
		
		const systeminfo = uni.getSystemInfoSync()
		scroll_height.value = systeminfo.windowHeight - 60
		search()
	})
	onPullDownRefresh(() => {
		search(() => uni.stopPullDownRefresh())
	})
	const selectOne = (item) => {
		const index = list_select.value.indexOf(item.id); // 检查是否存在
		if (index !== -1) {
			list_select.value.splice(index, 1);
		} else {
			list_select.value.unshift(item.id);
		}
	}
	const search = async (cb) => {
		const {
			data
		} = await uni.$http.get("xcx/info/role/queryZbGYS", {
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
	const sure = ()=>{
		if(list_select.value.length == 0){
			uni.$showMsg('请选择供应商')
		}else{
			uni.$emit("changeSupplierIds",list_select.value)
			uni.navigateBack()
		}
	}
</script>

<style lang="scss">
	.container {
		margin: 6px 8px;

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

		.select {
			background-color: #55aaff;
		}

		.container-bottom {
			width: calc(100% - 16px);
			position: absolute;
			bottom: 2px;
			height: 38px;
			left: 8px;
			line-height: 38px;
			font-size: 14px;
			text-align: center;
			background-color: #4f6c7a;
			border: 1px darkgray solid;
			color: white;
			z-index: 100;

			&:active {
				background-color: #394e58;
			}

		}
	}
</style>