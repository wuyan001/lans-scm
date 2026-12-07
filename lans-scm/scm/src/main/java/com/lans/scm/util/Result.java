package com.lans.scm.util;

import com.alibaba.fastjson.JSON;
import lombok.Data;

@Data
public class Result {
    private int code;
    private Object data;
    private String msg;
    public static Result result(ResultCode resultCode, Object data){
        Result result = new Result();
        result.code = resultCode.getCode();
        if (result.code == ResultCode.SUCCESS.getCode()){
            result.data = data;
        }else{
            result.msg = (String) data;
        }
        return result;
    }

    public static Result success(Object data){
        Result result = new Result();
        ResultCode resultCode = ResultCode.SUCCESS;
        result.code = resultCode.getCode();
        result.data = data;
        return result;
    }
    public static Result success(){
        return success("ok");
    }
    public static Result error(String data){
        Result result = new Result();
        ResultCode resultCode = ResultCode.ERROR;
        result.code = resultCode.getCode();
        result.msg = data;
        return result;
    }

    public static String errorJSON(String result) {
        return JSON.toJSONString(error(result));
    }
    public static String errorJSON(int code, String msg) {
        Result result = new Result();
        result.code = code;
        result.msg = msg;
        return JSON.toJSONString(result);
    }

    public static String okJSON(Object data){
        return JSON.toJSONString(success(data));
    }



}
