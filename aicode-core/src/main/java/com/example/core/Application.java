package com.example.core;

/**
 * 核心业务模块入口
 */
public class Application {

    public static void main(String[] args) {
        System.out.println("aicode-core 模块启动成功！");
        System.out.println("项目版本: " + getVersion());
    }

    private static String getVersion() {
        return "1.0.0-SNAPSHOT";
    }
}
