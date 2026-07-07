package com.hbird.search.lucene;

/**
 * @program: gas_watch_plat
 * @description:
 * @author: zhb
 * @create: 2026-03-15 07:35
 */
public class PhoneInfo {

    private String phone;
    private int isp;

    public PhoneInfo(String phone, int isp) {
        this.phone = phone;
        this.isp = isp;
    }

    public PhoneInfo( int isp) {
        this.isp = isp;
    }

    public String getPhone() {
        return phone;
    }

    public int getIsp() {
        return isp;
    }

    @Override
    public String toString() {
        return "PhoneInfo{" +
                "phone='" + phone + '\'' +
                ", isp=" + isp +
                '}';
    }
}

