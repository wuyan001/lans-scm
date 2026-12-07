package com.lans.scm.controller.system;

import com.lans.scm.json.Route;
import com.lans.scm.util.Result;
import com.lans.scm.util.RouteUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class RouteController {
    @Autowired
    RouteUtils routeUtils;
    @GetMapping("/route/getRoutes")
    public Result getAsyncRoutes(){
        List<Route> list = routeUtils.buildRouteTree();
        return Result.success(list);
    }

}
