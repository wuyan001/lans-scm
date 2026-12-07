<template>
	<view class="container" v-show="visible" @click="closeDialog" :class="{ fade }">
		<view class="wapper" :class="{fade}">
			<view class="title">
				<text>{{title}}</text>
			</view>
			<view class="body">
				<slot></slot>
			</view>

			<view class="footer">
				<slot name="footer"></slot>
			</view>

		</view>

	</view>
</template>

<script setup>
	import {
		watch,
		ref
	} from "vue";
	const props = defineProps({
		title: {
			type: String,
			default: ''
		},
		visible: {
			type: Boolean,
			default: false,
		},
		click_coutline:{
			type: Boolean,
			default: true,
		}
	})
	const emits = defineEmits(['update:visible'])

	const fade = ref(false)
	watch(() => props.visible, newVal => {
		setTimeout(() => {
			fade.value = newVal
		}, 10)
	}, {
		immediate: true
	})
	const closeDialog = () => {
		if(props.click_coutline){
			emits('update:visible', false)
		}
		
	}
</script>

<style lang="scss">
	.container {
		position: fixed;
		top: 0;
		background-color: rgba(0, 0, 0, 0);
		left: 0;
		width: 100%;
		height: 100%;

		&.fade {
			background-color: rgba(0, 0, 0, .5);
		}
	
	.wapper {
			position: absolute;
			width: 600rpx;
			padding: 20rpx 10rpx 30rpx 20rpx;
			background-color: #fff;
			border-radius: 24rpx;
			left: 50%;
			top: 50%;
			opacity: 0;
			transform: translate(-50%, -70%);

			&.fade {
				opacity: 1;
				transform: translate(-50%, -50%);
				transition: all .4s;
			}

			.title {
				text-align: center;
				font-weight: bold;
				margin-bottom: 20rpx;
			}

		}
	}
</style>
