package com.streamx.githhub.utils;

import static com.streamx.githhub.Constants.EVENT_DATA;
import static com.streamx.i18n.MessageProvider.msg;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamx.exception.GitHubActionException;
import io.quarkiverse.githubaction.Inputs;
import java.util.Map;
import java.util.Optional;

public final class EventDataParser {

  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  private EventDataParser() {
  }

  public static Map<String, Object> parse(Inputs inputs) throws GitHubActionException {
    Optional<String> eventDataOpt = inputs.get(EVENT_DATA);
    if (eventDataOpt.isPresent()) {
      try {
        return OBJECT_MAPPER.readValue(eventDataOpt.get(),
            new TypeReference<Map<String, Object>>() {});
      } catch (JsonProcessingException exc) {
        throw new GitHubActionException(msg.failedToParseEventData(exc.getMessage()), exc);
      }
    }
    return null;
  }

}
