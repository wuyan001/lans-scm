<template>
	<view class="goods-item">
		<view class="left-right">
			<!-- 左侧的盒子 -->
			<view class="goods-item-left">
				<radio :checked="goods.goods_state" color="#C00000" v-if="showRadio" @click="radioClickHandler"></radio>
				<image :src="goods.goods_small_logo || defaultPic" class="goods-pic"></image>
				<picker class="daycare-box" v-if="showMultiUnit&&goods.multiUnit" @change="bindGoodsUnit"
					:value="unitIndex" :range="unitArray">
					<view class="daycare" @click="showUnit">多计量</view>
				</picker>
			</view>
			<!-- 右侧的盒子 -->
			<view class="goods-item-right">
				<!-- 商品的名字 -->
				<view class="goods-name">{{goods.name}}</view>
				<view style="display: flex;justify-content: space-between;">
					<view class="goods-spec">规格: {{goods.spec}}</view>
					<!-- 	<view class="daycare" v-if="showMultiUnit&&goods.multiUnit">多计量</view> -->
				</view>
				<view class="count_pre">
					<view class="goods-price" v-if="showPrice">单价￥:{{goods.price}}/{{goods.unit_base}}</view>
					<text>可订货量：-</text>
					<!-- <text>门店库存：-</text> -->
				</view>
				<view class="goods-info-box">
					<view class="goods-dhunit">订货单位:&ensp;{{goods.unit_base}}</view>
					<uni-number-box :step="0.5" :min="0" :value="goods.order_count" v-if="showNum" :max="9999"
						@change="numChangeHandler"></uni-number-box>
				</view>
			</view>
		</view>
		<view class="tubiao">
			<view class="left">
				<image v-if="!goods.favourite" class="img_sc" @click="btnsc" src="@/static/icon_shoucang.png"></image>
				<image v-else class="img_sc" @click="btnsc" src="@/static/icon_shoucang2.png"></image>
				<image class="img_ps" src="@/static/icon_ps.png"></image>
			</view>
			<text v-if="showSupplier" class="tishi" @click="tishiClickHandler(goods)">供应商：{{goods.supplierName}}</text>
		</view>
	</view>
</template>

<script>
	import {
		useUserStore
	} from "@/stores/user.js"
	import { onMounted } from "vue"
	const userStore = useUserStore() //不是响应式的
	export default {
		props: {
			goods: {
				type: Object,
				default: () => {}
			},
			showRadio: {
				type: Boolean,
				// 默认情况下，不会展示 radio 组件
				default: false
			},
			showNum: {
				type: Boolean,
				default: false
			},
			showMultiUnit: {
				type: Boolean,
				default: false
			},
			showSupplier: {
				type: Boolean,
				default: true
			},
			showPrice: {
				type: Boolean,
				default: true
			}
		},
		data() {
			return {
				// 默认的图片
				defaultPic: "../../static/icon_shucai.png",
				unitArray: [],
				list_units: [],
				unitIndex: 0
			};
		},
		computed: {
			userinfo() {
				return userStore.userinfo
			}
		},
		mounted() {
			this._initUnitArray()
		},
		methods: {
			// 预填充 picker 数据，解决首次点击 picker 为空的问题
			_initUnitArray() {
				const listUnits = this.goods.list_units
				if (!Array.isArray(listUnits) || listUnits.length === 0) return
				this.list_units = listUnits
				this.unitArray = listUnits
					.map(item => item.currUnitName + "    (1" + item.currUnitName + " = " + item.ratio + item
						.baseUnitName + ")")
				this.unitIndex = 0
			},
			// 这是 radio 组件的 点击事件处理函数
			radioClickHandler() {
				this.$emit('radio-change', {
					id: this.goods.id,
					goods_state: !this.goods.goods_state
				})
			},
			// 监听到了 NumberBox 组件数量变化的事件
			numChangeHandler(val) {
				this.goods.order_count = +val
				this.$emit('num-change', this.goods)
			},
			btnsc() {
				let content = '确认收藏此商品吗'
				let url = 'xcx/goodslist/addFavourite'
				if (this.goods.favourite) {
					content = '确认取消收藏吗'
					url = 'xcx/goodslist/removeFavourite'
				}

				//收藏/取消收藏
				uni.showModal({
					title: '提示',
					content: content,
					success: (res) => {
						if (res.confirm) {
							const goodslist = {
								goodsId: this.goods.id,
								deptId: this.userinfo.deptId,
								mdId: this.userinfo.mdId,
								uid: this.userinfo.uid
							}
							uni.$http.post(url, goodslist)
								.then(res => {
									if (res.data.code == 200) {
										this.goods.favourite = !this.goods.favourite
									} else {
										uni.$showMsg(res.msg)
									}
								})
						}
					}
				})
			},

			// 点击"多计量"时，刷新 picker 数据
			showUnit() {
				this._initUnitArray()
			},

			// 提示文本点击事件处理函数
			tishiClickHandler(goods) {
				uni.navigateTo({
					url: "/subpkg/searchsupplier2/searchsupplier2?goodsName=" +
						goods.name + "&goodsUnit=" + goods.unit_base + "&goodsId=" + goods.id
				})
			},

			bindGoodsUnit(e) {
				const index = e.detail.value
				const selected = this.list_units[index]
				if (selected) {
					this.goods.unit_base = selected.currUnitName
					var curr_ratio = selected.ratio / this.goods.ratio
					this.goods.price = (this.goods.price * curr_ratio).toFixed(1)
					this.goods.ratio = selected.ratio
					this.$emit('unit-change', this.goods)
				}
			}

		}
	}
</script>

<style lang="scss">
	.goods-item {
		width: 100%;
		box-sizing: border-box;
		background-color: #fffef8;
		padding: 10px 5px;
		border-bottom: 1px solid #f0f0f0;

		.left-right {
			display: flex;

			.daycare {
				font-size: 10px;
				margin-right: 2px;
				border: 0.5px #fbb957 solid;
				border-radius: 3px;
				color: #fbb957;
				padding: 0px 6px;

			}

			.goods-item-left {
				margin-right: 5px;
				display: flex;
				width: 64px;
				flex-wrap: wrap;
				justify-content: space-between;

				.goods-pic {
					width: 64px;
					height: 64px;
					display: block;
				}

				.daycare-box {
					width: 100%;
					margin-top: 4px;
					box-sizing: border-box;

					.daycare {
						text-align: center;
					}
				}
			}

			.goods-item-right {
				display: flex;
				flex: 1;
				flex-direction: column;
				justify-content: space-between;

				.goods-name {
					font-weight: 700;

				}

				.goods-spec {
					font-size: 12px;
				}

				.count_pre {
					display: flex;
					justify-content: space-between;
					font-size: 12px;

					.goods-price {
						color: #fbb957;
						font-size: 13px;
						// font-weight: 700;
					}
				}

				.goods-info-box {
					display: flex;
					justify-content: space-between;
					align-items: center;
					margin-top: 14px;


					.goods-dhunit {
						font-size: 12px;
					}
				}
			}


		}

		.tubiao {
			display: flex;
			align-items: center;
			font-size: 12px;
			margin-top: 6px;
			padding-right: 2px;

			.left {
				display: flex;
				justify-content: center;
				width: 60px;
				align-items: center;

				.img_sc {
					width: 20px;
					margin-left: 6px;
					height: 20px;
				}

				.img_ps {
					width: 17px;
					height: 17px;
					margin-left: 22px;
				}



			}

			.tishi {
				font-size: 12px;
				display: inline-block;
				flex: 1;
				min-width: 0;
				color: #fbb957;
				border-radius: 2px;
				padding: 0px 6px;
				white-space: nowrap;
				overflow: hidden;
				text-overflow: ellipsis;
				word-break: break-all;
			}

			.tishi:active {
				color: #f00
			}


		}


	}
</style>