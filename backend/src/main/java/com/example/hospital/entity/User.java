package com.example.hospital.entity;

/** 登录用户：返回页面时不包含密码。 */
public record User(int id, String username, String name, String role, String title) {}
