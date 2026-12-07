package com.lans.scm.controller.mobile.xcx;


import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.lans.scm.util.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.List;

@RestController
@RequestMapping("xcx/rpc")
public class RpcXcxController {
    @Autowired
    RestClient restClient;

    @GetMapping("/getHomedata")
    public Result getHomeData(){
         String result =  restClient.get().uri("/xcx/getHomedata").accept(MediaType.APPLICATION_JSON).retrieve().body(String.class);
        JSONObject obj = JSON.parseObject(result);
        return  Result.success(obj);
    }

    @GetMapping("/queryArticleById")
    public Result queryArticleById(int id){
        String uri = "/article/queryArticleById?id="+id;
        String result =  restClient.get().uri(uri).accept(MediaType.APPLICATION_JSON).retrieve().body(String.class);
        JSONObject obj = JSON.parseObject(result);
        return  Result.success(obj);
    }

}
