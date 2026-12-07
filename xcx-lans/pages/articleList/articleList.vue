<template>
	<view class="container">
		<uni-data-select @change="change" :clear="false" placeholder="请选择服务类型" :localdata="range"></uni-data-select>
		<view class="article" v-for="item in list " :key="item.order" @click="gotoArticle(item)">
			<text class="order">{{item.order}}.</text>
			<text class="title">{{item.title}}</text>
		</view>
		<view class="empty" v-if="total === 0">
			<uni-icons type="info" size="16"></uni-icons>

			<text>当前类别没有文章</text>
		</view>
	</view>
</template>

<script setup>
	import {
		onMounted,
		ref
	} from "vue";
	import {
		onPullDownRefresh,
		onReachBottom
	} from '@dcloudio/uni-app'
	const pageconfig = {
		page: 1,
		pageSize: 30,
		type: '安装'
	}
	var list = ref([])
	const total = ref(-1)
	onMounted(() => {
		//loadData()
	})

	//下拉选项
	const range = [{
			value: 0,
			text: "安装"
		},
		{
			value: 1,
			text: "拆机"
		},
		{
			value: 2,
			text: "操作"
		},
		{
			value: 3,
			text: "新品介绍"
		},
		{
			value: 4,
			text: "行业分析"
		},
	]

	const change = (index) => {
		let item = range.find(item => item.value === index)
		pageconfig.page = 1
		pageconfig.type = item.text
		list.value = list.value.splice(0, list.length)
		loadData()
	}

	const loadData = async (cb) => {
		const {
			data
		} = await uni.$http.post('/article/findArticleList', pageconfig)
		data.data.forEach((item, i) => {
			item.order = list.value.length + i + 1
		})
		list.value = [...list.value, ...data.data]
		total.value = data.total
		cb && cb()
	};
	const gotoArticle = (item) => {
		uni.$articleId = item.id
		uni.navigateTo({
			url: '/pages/instruction/instruction?articleId=' + item.id
			// url:'/pages/instruction/instruction'
		})
	}

	onPullDownRefresh(() => {
		pageconfig.page = 1
		list.value.splice(0, list.value.length)
		loadData(() => {
			uni.$showMsg('刷新完毕')
			uni.stopPullDownRefresh()
		})
	})
	onReachBottom(() => {
		console.log('chufale');
		if (pageconfig.page * pageconfig.pageSize >= total.value) {
			return uni.$showMsg('数据加载完毕!')
		}
		pageconfig.page++
		loadData()

	})
</script>

<style lang="scss">
	.container {
		width: 100%;

		.uni-select {
			border-right: none;
		}

		.article {
			display: flex;
			height: 60rpx;
			line-height: 60rpx;
			color: black;
			padding: 0 10rpx;
			font-weight: bold;
			border-bottom: 1px solid lightgray;

			.title {
				margin-left: 6rpx;
				display: block;
				white-space: nowrap;
				overflow: hidden;
				text-overflow: ellipsis;
			}
		}

		.empty {
			margin-top: 100px;
			display: flex;
			justify-content: center;
			align-items: center;

			text {
				font-size: 12px;
			}

		}
	}
</style>
