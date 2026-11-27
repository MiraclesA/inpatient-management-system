package com.example.hospital.entity;

/**
 * 登录用户的基本资料。record 是 Java 17 提供的数据载体，自动生成构造方法和访问方法。
 * 例如 user.username() 读取用户名；这里不保存密码，返回前端时也不会包含密码。
 * @param role 角色，如 doctor、nurse 或 admin，用于服务端权限检查
 */
public record User(int id, String username, String name, String role, String title) {}
