package com.example.hospital.service;

import com.example.hospital.entity.User;
import com.example.hospital.mapper.StateMapper;
import com.example.hospital.service.HospitalService.ApiException;
import java.util.*;

/** 出院申请、费用标记和审核。 */
final class DischargeService extends HospitalSupport {
  DischargeService(StateMapper mapper) { super(mapper); }

  // 无需登录的业务入口；未匹配时交回总入口继续判断。
  Object handlePublic(String method, String path, Map<String, Object> body) throws Exception {
    // 根据床位找到在院病人，创建待医生审核的申请；费用字段仅为待核实的演示数据。
    if (method.equals("POST") && path.equals("/discharges")) {
      String ward = str(body.get("wardId")), bed = str(body.get("bed"));
      if (ward.isBlank() || bed.isBlank()) throw new ApiException(400, "请选择病房和病床");
      var patient =
          rows("patients").stream()
              .map(this::obj)
              .filter(x -> eq(x.get("wardId"), ward) && eq(x.get("bed"), bed))
              .findFirst()
              .orElseThrow(() -> new ApiException(404, "该病床暂无在院病人"));
      if (rows("discharges").stream()
          .map(this::obj)
          .anyMatch(
              d ->
                  eq(d.get("patientId"), patient.get("id"))
                      && (eq(d.get("status"), "待主治医生审核") || eq(d.get("status"), "待管理员审核"))))
        throw new ApiException(409, "该病人已有待审核的出院申请");
      var fees =
          map(
              "drug",
              map("label", "药物费用（待核实）", "amount", 0, "paid", false),
              "material",
              map("label", "耗材费用（待核实）", "amount", 0, "paid", false),
              "check",
              map("label", "检查费用（待核实）", "amount", 0, "paid", false));
      var record =
          map(
              "id",
              id("D"),
              "patientId",
              patient.get("id"),
              "applyTime",
              now(),
              "status",
              "待主治医生审核",
              "fees",
              fees,
              "doctorApproved",
              null,
              "doctorNote",
              "",
              "cured",
              Boolean.TRUE.equals(patient.get("cured")),
              "reviewNote",
              "费用金额待核实，演示数据不代表实际收费");
      rows("discharges").add(0, record);
      mapper.save();
      return record;
    }
    return UNHANDLED;
  }

  // 只有总入口完成身份验证后，才会调用此方法。
  Object handleAuthenticated(String method, String path, Map<String, String[]> params,
      User user, Map<String, Object> body) throws Exception {
    String[] p = path.split("/");
    if (method.equals("GET") && path.equals("/discharges")) {
      role(user, "doctor", "admin", "nurse");
      return rows("discharges").stream()
          .map(this::obj)
          .filter(d -> q(params, "status").isEmpty() || eq(d.get("status"), q(params, "status")))
          .map(
              d -> {
                var copy = new LinkedHashMap<>(d);
                var patient = find("patients", d.get("patientId"));
                copy.put("patient", patient == null ? null : enriched(patient));
                return copy;
              })
          .toList();
    }
    if (method.equals("POST") && p.length == 4 && p[1].equals("discharges"))
      return discharge(user, p[2], p[3], body);
    return UNHANDLED;
  }

  /**
   * 出院审核流程：医生审核 -> 管理员确认费用 -> 管理员终审。
   * 各步骤检查角色和当前状态；终审通过时移除在院病人记录，床位随之变为空闲。
   * pay-fee 在这里仅修改演示费用标记，不连接真实支付系统。
   */
  private Object discharge(User user, String id, String action, Map<String, Object> body)
      throws Exception {
    var d = require("discharges", id, "出院申请不存在");
    if (action.equals("doctor-review")) {
      role(user, "doctor");
      if (!eq(d.get("status"), "待主治医生审核")) throw new ApiException(409, "当前节点不可由主治医生审核");
      boolean approve = Boolean.TRUE.equals(body.get("approve"));
      if (approve
          && !Boolean.TRUE.equals(d.get("cured"))
          && !Boolean.TRUE.equals(body.get("curedAgreed")))
        throw new ApiException(409, "未治愈时需确认协商同意");
      d.put("doctorApproved", approve);
      d.put(
          "doctorNote",
          str(body.get("note")).isBlank() ? (approve ? "同意出院" : "不同意出院") : body.get("note"));
      d.put("status", approve ? "待管理员审核" : "已驳回");
    } else if (action.equals("pay-fee")) {
      role(user, "admin");
      var fees = obj(d.get("fees"));
      if (!fees.containsKey(str(body.get("feeKey")))) throw new ApiException(400, "费用项不存在");
      obj(fees.get(str(body.get("feeKey")))).put("paid", true);
    } else if (action.equals("admin-review")) {
      role(user, "admin");
      if (!eq(d.get("status"), "待管理员审核")) throw new ApiException(409, "当前节点不可由住院管理人员审核");
      if (Boolean.TRUE.equals(body.get("approve"))) {
        if (!Boolean.TRUE.equals(d.get("doctorApproved")))
          throw new ApiException(409, "主治医生尚未同意出院");
        if (obj(d.get("fees")).values().stream()
            .map(this::obj)
            .anyMatch(f -> !Boolean.TRUE.equals(f.get("paid"))))
          throw new ApiException(409, "住院费尚未缴清，不能通过");
        d.put("status", "已通过");
        d.put("reviewNote", "费用已缴清且主治医生同意，准予出院");
        rows("patients").removeIf(x -> eq(obj(x).get("id"), d.get("patientId")));
      } else {
        d.put("status", "已驳回");
        d.put("reviewNote", body.getOrDefault("note", "审核未通过"));
      }
    } else throw new ApiException(404, "接口不存在");
    mapper.save();
    return d;
  }}
