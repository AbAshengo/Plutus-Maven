package org.wkd.CustomModules;

import java.util.Map;
import java.util.Objects;

public class HttpCallType {
    public String callType;
    public Map<String, Object> data;

    public HttpCallType(String callType, Map<String, Object> content){
        if(Objects.nonNull(callType))
            this.callType = callType;

        if(Objects.nonNull(content))
            this.data = content;
    }
}
