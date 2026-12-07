<template>
	<view class="container">
		<uni-search-bar @input="input" v-model="goodsName" :radius="100" placeholder="请输入商品名称或简拼"
			cancelButton="none"></uni-search-bar>
		<scroll-view scroll-y="true" class="content">
			<block v-for="(goods, i) in list_data" :key="goods.id">
				<my-goods :goods="goods" :show-num="true" :showMultiUnit="true" :unit-change="unitchange"
					@num-change="numchange"></my-goods>
			</block>
		</scroll-view>

		<view class="bottom">
			<my-settle></my-settle>
		</view>
	</view>
</template>

<script setup>
	import { ref } from 'vue'
	import { onShow } from '@dcloudio/uni-app'
	import { useUserStore } from '@/stores/user';
	import { useCartStore } from '@/stores/cart';
	const userinfo = useUserStore().userinfo
	const cartStore = useCartStore()
	const list_data = ref([])
	const goodsName = ref('')
	var timer = null
	const input = (e) => {
		clearTimeout(timer)
		timer = setTimeout(() => {
			searchGoods(e.trim())
		}, 500)
	}
	onShow(() => {
		goodsName.value = ''
		list_data.value = []
	})
	const unitchange = (e) => {
		//1.判断数量是否是1--是的话就保存
		var orderCount = e.order_count
		if (orderCount > 0) {
			cartStore.updateCart(e)
		}
	}


	//模糊查询商品
	const searchGoods = async (goodsname_dim) => {
		if (goodsname_dim != '') {
			const { data } = await uni.$http.get('xcx/goodslist/searchGoodsDim', {
				uid: userinfo.uid,
				goodsName: goodsname_dim,
				enterpriseId: userinfo.enterpriseId
			})

			const pre_result = data.data
			if (cartStore.list_cart.length == 0) {
				pre_result.forEach(goods => {
					goods.order_count = 0
					if (goods.price == null) {
						goods.price = "0"
					}
				})
			} else {
				pre_result.forEach(goods => {
					const cart_goods = cartStore.list_cart.find(item => item.id === goods.id)
					if (cart_goods != null) {
						goods.order_count = cart_goods.order_count
					}
					if (goods.price == null) {
						goods.price = "0"
					}



				})
			}
			list_data.value = pre_result
		}


	}
	const numchange = (goods) => {
		cartStore.updateCart(goods)
	}
</script>

<style lang="scss">
	.container {
		position: relative;
		height: 100vh;
		overflow-y: hidden;
		display: flex;
		flex-direction: column;

		.content {
			flex: 1;
			margin-bottom: 50px;
			overflow-y: auto;
		}

		.bottom {
			width: 100%;
			position: absolute;
			bottom: 0;
			left: 0;
		}
	}
</style>