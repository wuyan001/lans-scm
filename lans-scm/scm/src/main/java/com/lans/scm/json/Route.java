package com.lans.scm.json;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Route {
    private String path;
    private String name;
    private String component;
    private Meta meta;
    private long menuId;

    private String redirect;

    private List<Route> children;

    @Data
    public static class Meta{
        private String title;
        private String icon;
        private boolean showLink;
        private boolean showParent = true;
        private int rank;
        private String activePath;
        private boolean keepAlive = false;
        private List<String> roles;
        private List<String> auths ;
    }
}
