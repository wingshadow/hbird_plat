package com.hbird.utils;

import cn.hutool.http.ContentType;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;

/**
 * @program: hbird_plat
 * @description:
 * @author: zhb
 * @create: 2026-07-27 11:43
 */
public class MediaMTXTest {
    private static final String API = "http://127.0.0.1:9997";

    public static void main(String[] args) {
        String rtsp =
                "rtsp://admin:rykj2808@192.168.8.88:554/stream2&channel=1";
        String streamId = "camera1";
        addPath(streamId, rtsp);
        System.out.println("播放地址:" + "http://127.0.0.1:8888/" + streamId + "/index.m3u8"
        );
    }


    /**
     * 创建MediaMTX Path
     */
    private static void addPath(String streamId, String rtsp) {
        JSONObject json = new JSONObject();
        json.set("source", rtsp);
        json.set("sourceOnDemand", true);
        HttpResponse response =
                HttpRequest.post(API + "/v3/config/paths/add/" + streamId)
                        .header("Content-Type", ContentType.JSON.getValue())
                        .body(json.toString()).execute();

        System.out.println("状态:" + response.getStatus());
        System.out.println("返回:" + response.body());
    }
}
