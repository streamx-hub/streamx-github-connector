package com.streamx.ingestion.payload;

import static com.streamx.i18n.MessageProvider.msg;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamx.exception.GitHubActionException;
import io.cloudevents.CloudEvent;
import io.cloudevents.core.builder.CloudEventBuilder;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public class CloudEventFactory {

  private static final URI EVENT_SOURCE = URI.create("streamx-github-connector");
  private static final String DATA_CONTENT_TYPE = "application/json";
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  public static CloudEvent createEventWithData(String eventType, String subject, byte[] content,
      Map<String, Object> eventData) throws GitHubActionException {
    String base64Content = Base64.getEncoder().encodeToString(content);
    Map<String, Object> dataMap = new LinkedHashMap<>();
    dataMap.put("content", base64Content);
    if (eventData != null && !eventData.isEmpty()) {
      dataMap.putAll(eventData);
    }
    String dataJson = serializeToJson(dataMap);
    return CloudEventBuilder.v1()
        .withId(UUID.randomUUID().toString())
        .withSource(EVENT_SOURCE)
        .withType(eventType)
        .withSubject(subject)
        .withTime(OffsetDateTime.now())
        .withDataContentType(DATA_CONTENT_TYPE)
        .withData(DATA_CONTENT_TYPE, dataJson.getBytes(StandardCharsets.UTF_8))
        .build();
  }

  public static CloudEvent createEventWithData(String eventType, String subject, byte[] content)
      throws GitHubActionException {
    return createEventWithData(eventType, subject, content, null);
  }

  public static CloudEvent createEmptyEvent(String eventType, String subject,
      Map<String, Object> eventData) throws GitHubActionException {
    CloudEventBuilder builder = CloudEventBuilder.v1()
        .withId(UUID.randomUUID().toString())
        .withSource(EVENT_SOURCE)
        .withType(eventType)
        .withSubject(subject)
        .withTime(OffsetDateTime.now());
    if (eventData != null && !eventData.isEmpty()) {
      String dataJson = serializeToJson(eventData);
      builder.withDataContentType(DATA_CONTENT_TYPE)
          .withData(DATA_CONTENT_TYPE, dataJson.getBytes(StandardCharsets.UTF_8));
    }
    return builder.build();
  }

  public static CloudEvent createEmptyEvent(String eventType, String subject)
      throws GitHubActionException {
    return createEmptyEvent(eventType, subject, null);
  }

  private static String serializeToJson(Map<String, Object> data) throws GitHubActionException {
    try {
      return OBJECT_MAPPER.writeValueAsString(data);
    } catch (JsonProcessingException exc) {
      throw new GitHubActionException(
          msg.failedToSerializeCloudEventData(exc.getMessage()), exc);
    }
  }

}
