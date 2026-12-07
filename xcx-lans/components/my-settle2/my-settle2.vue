<template>
	<view class="container">
	    <view class="title">
			<text>合计:&emsp;</text>
			<text class="price"> ¥{{money.toFixed(1)||'0.00'}}</text>
			
			<view class="jiesuan" @click="submit">
				<image   style="width: 30px;height: 30px;margin-right: 14px;" src="@/static/icon_cart.png" mode=""></image>
			    <text class="jiaobiao" v-if="count_goods >  0 "> {{count_goods}}</text>
			
			</view>
			<!-- <button class="bt" type="default" size="mini" @click="submit">选择</button> -->
		</view>
	</view>
</template>

<script setup>
import { useCartStore } from '@/stores/pickcart.js';
import { storeToRefs } from "pinia";
import {ref,defineProps} from "vue"
// import { OrderType } from '@/utils/commonutils';
const cartStore = useCartStore()
const {count_goods,money} =storeToRefs(cartStore)

// const props = defineProps({
//     orderType:{
// 		type:Number,
// 		default:OrderType.SG
// 	}
// })

const submit = ()=>{
	// console.log("===============")
	// console.log(props.orderType)
	if(cartStore.list_cart.length > 0 ){
		cartStore.saveCartToStorage()
		uni.navigateTo({
			url: '/subpick/cart/cart'
		})
	}else{uni.$showMsg("请先选择商品")}
	
}
	
</script>

<style lang="scss">
 .container{
	 height: 50px;
	 font-size: 12px;
	 padding-right: 12px;
	 background-color: white;
	 z-index: 99;
	 .title{
		 display: flex;
		 height: 100%;
		 justify-content: flex-end;
		  align-items: center;
		 .price{
		 		 color: red;
		 }
		 .bt{
			 margin: 0 2px 0 8px;
		 }
	 }
	 .jiesuan{
		 position: relative;
		 margin-left: 12px;
		.jiaobiao{
			position: absolute;
			right: 0;
			display: inline-block;
			width: 16px;
			height: 16px;
			line-height: 16px;
			border-radius: 50%;
			color: white;
			text-align: center;
			top: -6px;
			background-color: #f00;
		}
	 }

 }
</style>