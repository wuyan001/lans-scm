<template>
	<view class="container">
		<view class="tabs">
			<view class="tab2" @click="gotopage('/subchart/daychart/daychart')">
				<view class="left">
					<image class="img" src="../../static/tp_order.png"></image>
				</view>
				<view class="right">
					<text>每日采购报表</text>
				</view>
			</view>
			<view class="tab2" @click="gotopage('/subchart/mdsupplierchart/mdsupplierchart')">
				<view class="left">
					<image class="img" src="../../static/tp_order.png"></image>
				</view>
				<view class="right">
					<text>供应商报表</text>
				</view>
			</view>
			<view class="tab2" @click="gotopage('/subchart/mdgoodschart/mdgoodschart')">
				<view class="left">
					<image class="img" src="../../static/tp_order.png"></image>
				</view>
				<view class="right">
					<text>货品报表</text>
				</view>
			</view>
		</view>
	</view>
</template>

<script setup>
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