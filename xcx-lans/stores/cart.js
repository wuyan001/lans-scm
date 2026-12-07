import { defineStore } from 'pinia';
import { ref,computed } from 'vue';

export const useCartStore = defineStore('cart', ()=>{
	   const list_cart = ref(JSON.parse(uni.getStorageSync("cart") || '[]'))
	   const count_goods = computed(()=>list_cart.value.length )
	   const money = computed(()=> list_cart.value.reduce((total,item)=> {
		      const price = parseFloat(item.price||"0");  
		       const count = parseFloat(item.order_count);  
		       return total + (price * count);    
	   },0))
	  const updateCart= (goods)=>{
		  const index = list_cart.value.findIndex(item => item.id === goods.id)
		  if (index !=  -1) {
		  	if (goods.order_count === 0) {
		  	   list_cart.value.splice(index,1)
		  	}else{
		  		list_cart.value[index].order_count = goods.order_count
		  	}
		  } else {
			  if(goods.order_count === 0 ) return
		  	list_cart.value.unshift(goods)
		  }
	  }
	  
	  const saveCartToStorage = ()=>{
		  uni.setStorageSync("cart",JSON.stringify(list_cart.value))
	  }
	  const clearCartStorage = ()=>{
		   uni.setStorageSync("cart","[]")
	  }
	return {list_cart,updateCart,count_goods,money,saveCartToStorage,clearCartStorage}
});