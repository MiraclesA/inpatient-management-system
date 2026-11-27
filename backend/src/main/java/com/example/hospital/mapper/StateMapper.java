package com.example.hospital.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.*;
import java.util.Map;
import org.springframework.stereotype.Repository;

/** 文件存储适配器：已有数据损坏时停止启动，绝不覆盖。 */
@Repository
public class StateMapper {
  private final ObjectMapper json;
  private final Path file;
  private final Map<String, Object> state;

  public StateMapper(ObjectMapper json) throws IOException {
    this.json = json;
    file =
        Path.of(System.getenv().getOrDefault("HOSPITAL_DATA_PATH", "backend/data/state.json"))
            .toAbsolutePath();
    Files.createDirectories(file.getParent());
    if (Files.exists(file)) {
      state = json.readValue(file.toFile(), new TypeReference<>() {});
    } else {
      try (var input = getClass().getResourceAsStream("/seed.json")) {
        if (input == null) throw new IOException("缺少初始演示数据");
        state = json.readValue(input, new TypeReference<>() {});
      }
      save();
    }
    if (state == null
        || !state
            .keySet()
            .containsAll(
                java.util.Set.of(
                    "wards",
                    "patients",
                    "admissions",
                    "discharges",
                    "messages",
                    "treatmentPlans",
                    "checkRecords"))) throw new IOException("数据文件缺少必要字段");
  }

  public Map<String, Object> state() {
    return state;
  }

  public void save() throws IOException {
    Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
    json.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), state);
    try {
      Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    } catch (AtomicMoveNotSupportedException e) {
      Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }
  }
}
