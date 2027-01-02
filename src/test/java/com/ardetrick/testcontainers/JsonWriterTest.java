package com.ardetrick.testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class JsonWriterTest {

  @Test
  void writesObjectsArraysAndPrimitivesInOrder() {
    Map<String, Object> object = new LinkedHashMap<>();
    object.put("s", "a\"b");
    object.put("n", 3);
    object.put("flag", true);
    object.put("nothing", null);
    object.put("list", List.of("x", "y"));

    assertThat(JsonWriter.write(object))
        .isEqualTo(
            "{\"s\":\"a\\\"b\",\"n\":3,\"flag\":true,\"nothing\":null,\"list\":[\"x\",\"y\"]}");
  }

  @Test
  void writesNestedObjects() {
    Map<String, Object> session = new LinkedHashMap<>();
    session.put("access_token", Map.of("email", "u@example.com"));

    assertThat(JsonWriter.write(session))
        .isEqualTo("{\"access_token\":{\"email\":\"u@example.com\"}}");
  }

  @Test
  void writesAnyCollectionAsArrayInIterationOrder() {
    Map<String, Object> object = new LinkedHashMap<>();
    object.put("set", new LinkedHashSet<>(List.of("b", "a", "c")));
    object.put("deque", new ArrayDeque<>(List.of(2, 1)));
    object.put("empty", Set.of());

    assertThat(JsonWriter.write(object))
        .isEqualTo("{\"set\":[\"b\",\"a\",\"c\"],\"deque\":[2,1],\"empty\":[]}");
  }

  @Test
  void rejectsUnsupportedValueTypes() {
    assertThatThrownBy(() -> JsonWriter.write(Map.of("x", new Object())))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
