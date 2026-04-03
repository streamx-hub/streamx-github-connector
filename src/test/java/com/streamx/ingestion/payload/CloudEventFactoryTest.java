package com.streamx.ingestion.payload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamx.exception.GitHubActionException;
import io.cloudevents.CloudEvent;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CloudEventFactoryTest {

  private static final String TEST_EVENT_TYPE =
      "com.streamx.blueprints.web-resource.published.v1";
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  @Test
  void createEventWithDataShouldIncludeContent() throws Exception {
    CloudEvent event = CloudEventFactory.createEventWithData(
        TEST_EVENT_TYPE, "/test.html", "hello".getBytes());

    assertNotNull(event.getData());
    String dataJson = new String(event.getData().toBytes(), StandardCharsets.UTF_8);
    Map<String, Object> data = OBJECT_MAPPER.readValue(dataJson, Map.class);
    assertTrue(data.containsKey("content"));
    assertEquals(1, data.size());
  }

  @Test
  void createEventWithDataShouldMergeEventData() throws Exception {
    Map<String, Object> eventData = new LinkedHashMap<>();
    eventData.put("type", "web-resource/static");
    eventData.put("layoutKey", "contentPage.html");

    CloudEvent event = CloudEventFactory.createEventWithData(
        TEST_EVENT_TYPE, "/test.html", "hello".getBytes(), eventData);

    String dataJson = new String(event.getData().toBytes(), StandardCharsets.UTF_8);
    Map<String, Object> data = OBJECT_MAPPER.readValue(dataJson, Map.class);
    assertEquals(3, data.size());
    assertTrue(data.containsKey("content"));
    assertEquals("web-resource/static", data.get("type"));
    assertEquals("contentPage.html", data.get("layoutKey"));
  }

  @Test
  void createEventWithDataShouldHandleNullEventData() throws Exception {
    CloudEvent event = CloudEventFactory.createEventWithData(
        TEST_EVENT_TYPE, "/test.html", "hello".getBytes(), null);

    String dataJson = new String(event.getData().toBytes(), StandardCharsets.UTF_8);
    Map<String, Object> data = OBJECT_MAPPER.readValue(dataJson, Map.class);
    assertEquals(1, data.size());
    assertTrue(data.containsKey("content"));
  }

  @Test
  void createEmptyEventShouldHaveNoData() throws GitHubActionException {
    CloudEvent event = CloudEventFactory.createEmptyEvent(TEST_EVENT_TYPE, "/test.html");

    assertNull(event.getData());
    assertEquals(TEST_EVENT_TYPE, event.getType());
    assertEquals("/test.html", event.getSubject());
  }

  @Test
  void createEmptyEventWithEventDataShouldIncludeData() throws Exception {
    Map<String, Object> eventData = new LinkedHashMap<>();
    eventData.put("type", "web-resource/static");

    CloudEvent event = CloudEventFactory.createEmptyEvent(
        TEST_EVENT_TYPE, "/test.html", eventData);

    assertNotNull(event.getData());
    String dataJson = new String(event.getData().toBytes(), StandardCharsets.UTF_8);
    Map<String, Object> data = OBJECT_MAPPER.readValue(dataJson, Map.class);
    assertEquals(1, data.size());
    assertEquals("web-resource/static", data.get("type"));
  }

  @Test
  void createEventWithDataShouldIgnoreEmptyEventData() throws Exception {
    Map<String, Object> emptyData = new LinkedHashMap<>();

    CloudEvent event = CloudEventFactory.createEventWithData(
        TEST_EVENT_TYPE, "/test.html", "hello".getBytes(), emptyData);

    String dataJson = new String(event.getData().toBytes(), StandardCharsets.UTF_8);
    Map<String, Object> data = OBJECT_MAPPER.readValue(dataJson, Map.class);
    assertEquals(1, data.size());
    assertTrue(data.containsKey("content"));
  }

  @Test
  void createEmptyEventWithEmptyEventDataShouldHaveNoData() throws GitHubActionException {
    Map<String, Object> emptyData = new LinkedHashMap<>();

    CloudEvent event = CloudEventFactory.createEmptyEvent(
        TEST_EVENT_TYPE, "/test.html", emptyData);

    assertNull(event.getData());
  }

  @Test
  void createEmptyEventWithNullEventDataShouldHaveNoData() throws GitHubActionException {
    CloudEvent event = CloudEventFactory.createEmptyEvent(
        TEST_EVENT_TYPE, "/test.html", null);

    assertNull(event.getData());
  }

}
