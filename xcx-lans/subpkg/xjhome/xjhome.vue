<template>
	<view class="container">
		<view class="notify">
			<view class="left">
				<view class="tqyb">
					<text>天气预报</text>
				</view>
			</view>
			<view class="right">
				<uni-notice-bar show-icon scrollable text="您有新的询价单,请尽快处理." />
				<view class="notidetail">
					<view>收到订单23份</view>
					<view>收到订单23份</view>
					<view>收到订单23份</view>
				</view>
			</view>
		</view>
		<view class="tabs">
			<view class="tab2" @click="gotopage('/subpkg/xjlist/xjlist')">
				<view class="left">
					<image class="img" src="../../static/tp_order.png"></image>
				</view>
				<view class="right">
					<text>项目询价</text>
				</view>
			</view>
	<!-- 		<view class="tab2" @click="gotopage('/subpkg/xjquick/xjquick')">
				<view class="left">
					<image class="img" src="../../static/tp_order.png"></image>
				</view>
				<view class="right">
					<text>快速询价</text>
				</view>
			</view>
			<view class="tab2" @click="gotopage('/subpkg/supplierreceiptlist/supplierreceiptlist')">
				<view class="left">
					<image class="img" src="../../static/tp_jd.jpg"></image>
				</view>
				<view class="right">
					<text>采购项目</text>
				</view>
			</view> -->
			

		</view>
	</view>
</template>

<script setup>
	import {
		RoleType
	} from '@/utils/commonutils';
	import {
		useUserStore
	} from '@/stores/user.js'
	const userinfo = useUserStore().userinfo
	const gotopage = (url) => {
		uni.navigateTo({
			url: url
		})
	}
</script>

<style lang="scss">
	$base-color: #eff0f1;
	$base-font-color: #236952;

	.container {
		background-color: $base-color;
		height: calc(100vh - 40px);
		padding-top: 40px;

		.notify {
			display: flex;
			width: 80%;
			margin: 0 auto 20px;
			border-radius: 6px;
			font-size: 12px;
			overflow: hidden;
			box-shadow: 4px 4px 4px darkgray;

			height: 18vh;

			.left {
				background-color: white;
				width: 70px;
				margin-right: 5px;

				.tqyb {
					display: flex;
					height: 100%;
					width: 100%;
					justify-content: center;
					writing-mode: vertical-rl;
					align-items: center;

				}

			}

			.right {
				display: flex;
				flex-direction: column;
				flex: 1;

				.notidetail {
					padding: 4px;
					flex: 1;
					display: flex;
					justify-content: space-between;
					flex-direction: column;
					background-color: white;
				}
			}
		}

		.tabs {
			font-size: 12px;

			.img-common {
				width: 60px;
				height: 60px;

			}

			.tab-common {
				width: 80%;
				padding-left: 10px;
				padding-top: 6px;
				box-sizing: border-box;
				margin: 0px auto 30px;
				border-radius: 8px;
				background-color: white;
				display: flex;
			}

			.tab2 {
				@extend .tab-common;

				&:active {
					box-shadow: 3px 4px 6px 4px gray;
				}

				.left {
					.img {
						@extend .img-common;
					}
				}

				// .right {
				// 	flex: 1;
				// 	color: $base-font-color;
				// 	margin-left: 12px;

				// }
				.right {
					flex: 1;
					color: $base-font-color;
					margin-left: 12px;
					display: flex;
					justify-content: center;
					align-items: center;

					text {
						font-size: 18px;
						font-weight: bold;
						color: black;
					}

				}
			}

			.tab4 {
				width: 80%;
				box-sizing: border-box;
				margin: 0px auto 30px;

				display: flex;
				justify-content: space-between;

				.img {
					@extend .img-common;
				}

				.right {
					flex: 1;
					color: $base-font-color;
				}

				.tab4-left {
					@extend .tab-common;
					margin: 0px 0px;
					display: flex;

					&:active {
						box-shadow: 3px 4px 6px 4px gray;
					}

					.left {}

					.right {
						@extend .right;
					}
				}

				.gatter {
					width: 15px;
				}

				.tab4-right {
					@extend .tab-common;
					margin: 0px 0px;
					display: flex;

					&:active {
						box-shadow: 3px 4px 6px 4px gray;
					}

					.left {}

					.right {
						@extend .right;
					}
				}
			}
		}
	}
</style>