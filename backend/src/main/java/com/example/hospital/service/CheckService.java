package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
import com.example.hospital.service.HospitalService.ApiException;
import java.util.*;
import java.util.stream.Collectors;

/** 检查记录的查询和填写。 */
final class CheckService extends HospitalSupport {
  CheckService(StateMapper mapper) { super(mapper); }

  // 只有总入口完成身份验证后，才会调用此方法。
  Object handleAuthenticated(String method, String path, Map<String, String[]> params,
      User user, Map<String, Object> body) throws Exception {
    String[] p = path.split("/");
    if (method.equals("GET") && path.equals("/checks")) {
      role(user, "doctor", "nurse");
      var result =
          rows("checkRecords").stream()
              .map(this::obj)
              .filter(
                  c ->
                      q(params, "patientId").isBlank()
                          || eq(c.get("patientId"), q(params, "patientId")))
              .collect(Collectors.toCollection(ArrayList::new));
      Collections.reverse(result);
      return result;
    }
    // 只有医生能新增检查记录；先确认病人存在、内容非空，然后写入并保存。
    if (method.equals("POST") && path.equals("/checks")) {
      role(user, "doctor");
      var patient = require("patients", body.get("patientId"), "请选择病人");
      String content = str(body.get("content")).trim();
      if (content.isEmpty()) throw new ApiException(400, "请填写检查结果");
      var record =
          map(
              "id",
              id("C"),
              "patientId",
              patient.get("id"),
              "patientName",
              patient.get("name"),
              "doctor",
              user.name(),
              "time",
              now(),
              "content",
              content);
      rows("checkRecords").add(record);
      mapper.save();
      return record;
    }
    return UNHANDLED;
  }

}
