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
			<view class="tab2">
				<view class="left">
					<image class="img" src="../../static/tp_pd.png"></image>
				</view>
				<view class="right" @click="gotopage('/subpd/pdlist/pdlist')">
					<text>盘点</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
  const gotopage = (url) => {
  	uni.navigateTo({
  		url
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
			}
		}
</style>